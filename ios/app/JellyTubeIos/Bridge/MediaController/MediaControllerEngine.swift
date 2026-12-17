import AVFoundation
import Foundation
import os
import shared

private enum MediaControllerEngineError: Error {
    case emptyFile
}

private enum ScheduleResult {
    case scheduled
    /// 파일이 없거나 열 수 없거나 비어 있다.
    case unreadable
    /// 곡 길이 이상으로 탐색했다.
    case pastEnd
}

private let mcLog = Logger(subsystem: "com.kintmin.JellyTubeIos", category: "MediaController")

/// `os_log` 만으로는 `app_logs` 에 가지 않아 공유받은 로그에서 재생 실패가 보이지 않는다.
/// 거꾸로 `app_logs` 는 디버거 없이 뽑히지 않아 둘 다 남긴다.
private func playbackHistoryLog(_ message: String) {
    mcLog.info("\(message, privacy: .public)")
    SwiftAppLogKt.swiftPlaybackLog(message: message)
}

/// 수집기는 `message` 로 묶으므로 건마다 다른 값은 `detail` 에 싣는다.
private func playbackErrorLog(_ message: String, detail: String, mediaId: Int?) {
    mcLog.error("\(message, privacy: .public): \(detail, privacy: .public)")
    SwiftAppLogKt.swiftPlaybackFailedLog(message: message, detail: detail, mediaId: mediaId.map(String.init))
}

@MainActor
final class MediaControllerEngine {
    private let engine = AVAudioEngine()
    private let playerNode = AVAudioPlayerNode()
    private let pitchUnit = AVAudioUnitTimePitch()
    private let nowPlaying = NowPlayingCoordinator()

    private var queue: [MediaControllerItem] = []
    /// `play(...)` 가 받은 원래 순서. 셔플을 끌 때 되돌릴 기준이다.
    private var originalQueue: [MediaControllerItem] = []
    private var isShuffleEnabled = false
    private var isRepeatAllEnabled = false
    private var currentPlaylistId: Int?
    private var currentIndex: Int = 0
    private var currentFile: AVAudioFile?
    private var currentItemBaseOffset: TimeInterval = 0
    /// 구간을 걸 때마다 올린다. `stop()` 도 걸려 있던 구간의 완료 콜백을 부르므로, 콜백이 걸린 번호와
    /// 지금 번호가 다르면 이미 다른 곡으로 넘어간 뒤에 늦게 온 콜백이다. 그대로 따르면 한 곡을 더 건너뛴다.
    private var scheduleGeneration = 0
    /// 노드에 아직 재생할 구간이 걸려 있다. 없는 채로 `play()` 하면 소리 없이 재생 중으로 보인다.
    private var hasScheduledSegment = false
    /// 멈춘 엔진·노드에서는 재생 위치를 읽을 수 없다. 그동안은 이 값이 위치다.
    /// 읽을 수 있을 때마다, 그리고 구간을 새로 걸 때 갱신한다.
    private var lastKnownPosition: TimeInterval = 0
    private var isPlayingIntent = false
    /// 마지막으로 `곡 바뀜` 줄을 남긴 곡. 큐가 먼저 바뀐 뒤 거는 경로(삭제)에서는 `currentItem` 이 이미 새 곡이라 비교 기준이 못 된다.
    private var lastLoggedMediaId: Int?
    /// 들은 기록에 마지막으로 알린 소리 상태. 같은 값을 0.5초마다 다시 알리지 않는다.
    private var lastNotifiedSounding = false
    private var didConfigureAudioSession = false
    private var didStartEngine = false

    private var currentSpeed: Float = 1.0
    private var currentPitchSemitone: Int = 0

    private var broadcastTimer: DispatchSourceTimer?
    private var continuations: [UUID: AsyncStream<MediaControllerSnapshot>.Continuation] = [:]

    private var interruptionObserver: NSObjectProtocol?
    private var routeChangeObserver: NSObjectProtocol?
    private var configurationChangeObserver: NSObjectProtocol?

    init() {
        engine.attach(playerNode)
        engine.attach(pitchUnit)
        engine.connect(playerNode, to: pitchUnit, format: nil)
        engine.connect(pitchUnit, to: engine.mainMixerNode, format: nil)

        pitchUnit.rate = currentSpeed
        pitchUnit.pitch = Float(currentPitchSemitone * 100)

        wireRemoteCommands()
        subscribeSessionNotifications()
        startBroadcastTimer()
    }

    // MARK: - Public API

    func play(playlistId: Int, startMediaId: Int?, items: [MediaControllerItem]) {
        configureAudioSessionIfNeeded()
        ensureEngineRunning()

        let targetIndex = startMediaId
            .flatMap { id in items.firstIndex(where: { $0.id == id }) }
            ?? 0
        // 셔플 중에는 queue 가 섞여 있으므로 원래 순서와 비교해야 한다.
        let sameList = currentPlaylistId == playlistId && originalQueue.map(\.id) == items.map(\.id)

        playbackHistoryLog("play playlistId=\(playlistId) startMediaId=\(startMediaId ?? -1) items=\(items.count) targetIndex=\(targetIndex) sameList=\(sameList)")

        if targetIndex < items.count {
            let url = items[targetIndex].fileURL
            let exists = FileManager.default.fileExists(atPath: url.path)
            mcLog.info("startItem url=\(url.path, privacy: .public) exists=\(exists)")
        }

        if !sameList {
            currentPlaylistId = playlistId
            originalQueue = items
            queue = isShuffleEnabled ? items.shuffled() : items
        }

        let startId = (targetIndex < items.count) ? items[targetIndex].id : nil
        let scheduleIndex = startId.flatMap { id in queue.firstIndex(where: { $0.id == id }) } ?? 0
        let wasPlaying = isPlayingIntent
        // 실패 경로가 `isPlayingIntent` 를 보고 멈춤을 적는다. 먼저 켜면 짝 없는 멈춤만 남는다.
        let scheduled = schedulePlayable(from: scheduleIndex, startingSeconds: 0, reason: .playlistStart)
        if scheduled {
            isPlayingIntent = true
            if !wasPlaying { logPlayState(isPlaying: true, reason: .playlistStart) }
        }
        playIfIntended(scheduled)
        broadcast()
    }

    func pause(reason: PlaybackLogReason) {
        if playerNode.isPlaying {
            lastKnownPosition = currentTimeInItem
            playerNode.pause()
        }
        pauseEngine()
        if isPlayingIntent { logPlayState(isPlaying: false, reason: reason) }
        isPlayingIntent = false
        broadcast()
    }

    func resume(reason: PlaybackLogReason) {
        // 큐가 끝나 걸린 구간이 없으면 지금 곡을 처음부터 다시 건다.
        if !hasScheduledSegment {
            guard currentItem != nil, schedulePlayable(from: currentIndex, startingSeconds: 0, reason: reason) else {
                broadcast()
                return
            }
        }
        guard ensureEngineRunning() else {
            broadcast()
            return
        }
        if !playerNode.isPlaying {
            playerNode.play()
        }
        if !isPlayingIntent { logPlayState(isPlaying: true, reason: reason) }
        isPlayingIntent = true
        broadcast()
    }

    var hasNext: Bool {
        currentIndex + 1 < queue.count || (isRepeatAllEnabled && !queue.isEmpty)
    }

    func next(reason: PlaybackLogReason) {
        guard hasNext else { return }
        playIfIntended(schedulePlayable(from: currentIndex + 1, startingSeconds: 0, reason: reason))
        broadcast()
    }

    func previous(reason: PlaybackLogReason) {
        let target: Int
        if currentTimeInItem >= 3 {
            target = currentIndex
        } else if currentIndex > 0 {
            target = currentIndex - 1
        } else {
            target = isRepeatAllEnabled && !queue.isEmpty ? queue.count - 1 : currentIndex
        }
        playIfIntended(schedulePlayable(from: target, startingSeconds: 0, reason: reason))
        broadcast()
    }

    /// `queue` 는 섞기가 켜져 있으면 이미 섞인 순서다.
    var playOrder: [MediaControllerItem] { queue }

    func containsItem(mediaId: Int) -> Bool {
        queue.contains { $0.id == mediaId }
    }

    func skipTo(mediaId: Int) {
        guard let index = queue.firstIndex(where: { $0.id == mediaId }) else { return }
        let wasPlaying = isPlayingIntent
        let scheduled = schedulePlayable(from: index, startingSeconds: 0, reason: .user)
        if scheduled {
            isPlayingIntent = true
            if !wasPlaying { logPlayState(isPlaying: true, reason: .user) }
        }
        playIfIntended(scheduled)
        broadcast()
    }

    func seek(seconds: Double) {
        guard currentFile != nil else { return }
        playIfIntended(schedulePlayable(from: currentIndex, startingSeconds: max(0, seconds), reason: .seek))
        broadcast()
    }

    /// 범위는 Kotlin(`PlaybackRange`)이 맞춰서 넘긴다.
    func setSpeed(_ speed: Float) {
        currentSpeed = speed
        pitchUnit.rate = speed
        broadcast()
    }

    func setPitchSemitone(_ semitone: Int) {
        currentPitchSemitone = semitone
        pitchUnit.pitch = Float(semitone * 100)
        broadcast()
    }

    /// 범위와 페이드 곡선은 Kotlin(`SleepTimerFadeOut`)이 정해서 넘긴다.
    ///
    /// 스냅샷에 싣지 않으므로 `broadcast()` 하지 않는다.
    func setVolume(_ volume: Float) {
        playerNode.volume = volume
    }

    /// 지금 듣고 있는 곡은 자리를 지킨 채 나머지만 섞는다. 끄면 원래 순서로 되돌린다.
    func setShuffle(_ isShuffle: Bool) {
        guard isShuffleEnabled != isShuffle else { return }
        isShuffleEnabled = isShuffle

        let playingId = currentItem?.id
        if isShuffle {
            var shuffled = originalQueue.shuffled()
            if let playingId, let index = shuffled.firstIndex(where: { $0.id == playingId }) {
                shuffled.swapAt(0, index)
            }
            queue = shuffled
        } else {
            queue = originalQueue
        }
        currentIndex = playingId.flatMap { id in queue.firstIndex(where: { $0.id == id }) } ?? 0
        broadcast()
    }

    func setRepeatAll(_ isRepeat: Bool) {
        isRepeatAllEnabled = isRepeat
    }

    func addItem(_ item: MediaControllerItem, atStart: Bool) {
        originalQueue = atStart ? [item] + originalQueue : originalQueue + [item]

        if atStart {
            // 듣고 있던 곡이 한 칸 뒤로 밀린다. 큐가 비어 있었으면 밀릴 곡이 없다.
            let hadItems = !queue.isEmpty
            queue.insert(item, at: 0)
            if hadItems { currentIndex += 1 }
        } else {
            queue.append(item)
        }
        broadcast()
    }

    func removeItem(mediaId: Int) {
        originalQueue.removeAll { $0.id == mediaId }
        guard let index = queue.firstIndex(where: { $0.id == mediaId }) else { return }

        let wasCurrent = index == currentIndex
        queue.remove(at: index)

        if queue.isEmpty {
            stopPlayer()
            currentFile = nil
            currentIndex = 0
            lastKnownPosition = 0
            lastLoggedMediaId = nil
            if isPlayingIntent { logPlayState(isPlaying: false, reason: .removedCurrent, mediaId: mediaId) }
            isPlayingIntent = false
            pauseEngine()
            SwiftListeningRecordKt.swiftListeningCleared()
        } else if wasCurrent {
            // 빠진 자리를 이어받은 곡으로 넘어간다. 마지막 곡이었으면 한 칸 앞으로.
            let nextIndex = min(index, queue.count - 1)
            playIfIntended(schedulePlayable(from: nextIndex, startingSeconds: 0, reason: .removedCurrent))
        } else if index < currentIndex {
            currentIndex -= 1
        }
        broadcast()
    }

    func clearQueue() {
        if isPlayingIntent { logPlayState(isPlaying: false, reason: .queueCleared) }
        queue.removeAll()
        originalQueue.removeAll()
        currentPlaylistId = nil
        stopPlayer()
        currentFile = nil
        currentIndex = 0
        lastKnownPosition = 0
        lastLoggedMediaId = nil
        isPlayingIntent = false
        pauseEngine()
        SwiftListeningRecordKt.swiftListeningCleared()
        broadcast()
    }

    /// 같은 자리에 다른 파일이 들어온다(음원 편집 결과 등). 듣고 있던 곡이면 처음부터 다시 건다.
    func replaceItem(mediaId: Int, with item: MediaControllerItem) {
        if let index = originalQueue.firstIndex(where: { $0.id == mediaId }) {
            originalQueue[index] = item
        }
        guard let index = queue.firstIndex(where: { $0.id == mediaId }) else { return }
        queue[index] = item

        if index == currentIndex {
            playIfIntended(schedulePlayable(from: index, startingSeconds: 0, reason: .replaced))
        }
        broadcast()
    }

    /// 제목·그림처럼 보이는 정보만 바꾼다. 파일과 길이는 큐의 것을 둬서 듣던 곡을 다시 걸지 않는다.
    func updateItemInfo(mediaId: Int, with item: MediaControllerItem) {
        func updated(_ old: MediaControllerItem) -> MediaControllerItem {
            MediaControllerItem(
                id: old.id,
                title: item.title,
                description: item.description,
                artist: item.artist,
                fileURL: old.fileURL,
                artworkURL: item.artworkURL,
                durationSeconds: old.durationSeconds
            )
        }
        if let index = originalQueue.firstIndex(where: { $0.id == mediaId }) {
            originalQueue[index] = updated(originalQueue[index])
        }
        guard let index = queue.firstIndex(where: { $0.id == mediaId }) else { return }
        queue[index] = updated(queue[index])
        broadcast()
    }

    var currentItem: MediaControllerItem? {
        (0..<queue.count).contains(currentIndex) ? queue[currentIndex] : nil
    }

    var isPlayingNow: Bool { playerNode.isPlaying && isPlayingIntent }

    var positionMillis: Int64 { Int64(currentTimeInItem * 1000) }

    var durationMillis: Int64 {
        if let file = currentFile, file.processingFormat.sampleRate > 0 {
            return Int64(Double(file.length) / file.processingFormat.sampleRate * 1000)
        }
        return Int64((currentItem?.durationSeconds ?? 0) * 1000)
    }

    func snapshotStream() -> AsyncStream<MediaControllerSnapshot> {
        AsyncStream { continuation in
            let id = UUID()
            self.continuations[id] = continuation
            continuation.yield(self.currentSnapshot())
            continuation.onTermination = { [weak self] _ in
                Task { @MainActor [weak self] in
                    self?.continuations.removeValue(forKey: id)
                }
            }
        }
    }

    // MARK: - Scheduling

    /// [index] 부터 걸 수 있는 곡을 찾아 건다. 열 수 없는 파일과 끝을 넘긴 탐색은 다음 곡으로 넘긴다.
    /// 걸 곡이 없으면 재생을 멈추고 false 다.
    private func schedulePlayable(from index: Int, startingSeconds: TimeInterval, reason: PlaybackLogReason) -> Bool {
        var candidate = index
        var seconds = startingSeconds
        var unreadableCount = 0
        var didSkip = false
        // 멈춘 줄에 실을 대상이다. 실패 경로가 `currentIndex` 를 큐 끝 너머로 남겨 나중에는 읽을 수 없다.
        var attemptedMediaId: Int?
        for _ in 0..<queue.count {
            if candidate >= queue.count {
                guard isRepeatAllEnabled else { break }
                candidate = 0
            }
            if queue.indices.contains(candidate) { attemptedMediaId = queue[candidate].id }
            switch scheduleItem(at: candidate, startingSeconds: seconds, reason: reason) {
            case .scheduled:
                // `곡 바뀜` 로그와 달리 같은 곡이 다시 걸린 것도 알린다. 반복 한 바퀴가 여기로만 온다.
                if let listeningReason = didSkip ? .autoAdvance : reason.listeningReason {
                    SwiftListeningRecordKt.swiftListeningItemScheduled(
                        mediaId: Int32(queue[candidate].id),
                        reason: listeningReason
                    )
                }
                return true
            case .unreadable:
                unreadableCount += 1
                candidate += 1
                seconds = 0
                didSkip = true
            case .pastEnd:
                candidate += 1
                seconds = 0
                didSkip = true
            }
        }
        if unreadableCount > 0 {
            playbackErrorLog("걸 수 있는 곡이 없어 멈춤", detail: "unreadable=\(unreadableCount) from index=\(index) queue=\(queue.count)", mediaId: attemptedMediaId)
        }
        if isPlayingIntent {
            logPlayState(
                isPlaying: false,
                reason: unreadableCount > 0 ? .noPlayableItem : .queueEnd,
                mediaId: attemptedMediaId
            )
        }
        isPlayingIntent = false
        stopPlayer()
        pauseEngine()
        return false
    }

    /// 멈춘 엔진에서 `playerNode.play()` 를 부르면 예외로 죽는다.
    private func playIfIntended(_ scheduled: Bool) {
        if scheduled, isPlayingIntent, engine.isRunning { playerNode.play() }
    }

    /// `stop()` 은 걸려 있던 구간의 완료 콜백을 부른다. 세대를 함께 올려야 그 콜백이 다음 곡으로 넘기지 않는다.
    private func stopPlayer() {
        scheduleGeneration += 1
        hasScheduledSegment = false
        playerNode.stop()
    }

    private func scheduleItem(at index: Int, startingSeconds: TimeInterval, reason: PlaybackLogReason) -> ScheduleResult {
        guard queue.indices.contains(index) else { return .unreadable }
        stopPlayer()
        lastKnownPosition = startingSeconds
        let generation = scheduleGeneration

        let item = queue[index]
        let file: AVAudioFile
        do {
            file = try AVAudioFile(forReading: item.fileURL)
            guard file.length > 0 else { throw MediaControllerEngineError.emptyFile }
        } catch {
            playbackErrorLog("곡 파일을 열 수 없음", detail: error.localizedDescription, mediaId: item.id)
            currentFile = nil
            currentIndex = index
            currentItemBaseOffset = 0
            return .unreadable
        }

        currentFile = file
        currentIndex = index
        currentItemBaseOffset = startingSeconds

        let sampleRate = file.processingFormat.sampleRate
        let startFrame = AVAudioFramePosition(startingSeconds * sampleRate)
        let totalFrames = file.length
        guard startFrame < totalFrames else { return .pastEnd }
        let remaining = AVAudioFrameCount(totalFrames - startFrame)

        // 기본 콜백은 데이터를 렌더 스레드에 넘긴 시점(곡이 실제로 끝나기 전)에 불린다. 다 재생된 뒤에 넘어간다.
        playerNode.scheduleSegment(
            file,
            startingFrame: startFrame,
            frameCount: remaining,
            at: nil,
            completionCallbackType: .dataPlayedBack
        ) { [weak self] _ in
            Task { @MainActor in
                guard let self, self.scheduleGeneration == generation else { return }
                self.advanceOnCompletion()
            }
        }
        hasScheduledSegment = true
        if lastLoggedMediaId != item.id {
            lastLoggedMediaId = item.id
            SwiftAppLogKt.swiftPlaybackSongChangedLog(mediaId: String(item.id), title: item.title, reason: reason.rawValue)
        }
        return .scheduled
    }

    private func advanceOnCompletion() {
        hasScheduledSegment = false
        guard isPlayingIntent else { return }
        playIfIntended(schedulePlayable(from: currentIndex + 1, startingSeconds: 0, reason: .autoAdvance))
        broadcast()
    }

    // MARK: - Engine / session

    @discardableResult
    private func ensureEngineRunning() -> Bool {
        if !engine.isRunning {
            do {
                // 끼어들기가 끝나면 세션이 꺼져 있다. 다시 켜지 않으면 start() 가 계속 실패한다.
                if didConfigureAudioSession { try AVAudioSession.sharedInstance().setActive(true) }
                try engine.start()
                didStartEngine = true
            } catch {
                playbackErrorLog("오디오 엔진 시작 실패", detail: error.localizedDescription, mediaId: currentItem?.id)
            }
        }
        return engine.isRunning
    }

    /// iOS 는 엔진이 돌면 앱을 재생 중으로 본다. 소리가 멎는 자리마다 엔진도 세워야 제어 센터가 따라온다.
    private func pauseEngine() {
        if engine.isRunning { engine.pause() }
    }

    private func configureAudioSessionIfNeeded() {
        guard !didConfigureAudioSession else { return }
        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playback, mode: .default)
            try session.setActive(true)
            didConfigureAudioSession = true
            mcLog.info("audioSession activated category=\(session.category.rawValue, privacy: .public)")
        } catch {
            playbackErrorLog("오디오 세션 설정 실패", detail: error.localizedDescription, mediaId: currentItem?.id)
        }
        nowPlaying.configureCommandsIfNeeded()
    }

    private func subscribeSessionNotifications() {
        interruptionObserver = NotificationCenter.default.addObserver(
            forName: AVAudioSession.interruptionNotification,
            object: nil,
            queue: .main
        ) { [weak self] note in
            Task { @MainActor in self?.handleInterruption(note) }
        }
        // 출력 장치의 채널 수·샘플레이트가 바뀌면 엔진이 스스로 멈춘다. 다시 켜는 것은 앱의 몫이다.
        configurationChangeObserver = NotificationCenter.default.addObserver(
            forName: .AVAudioEngineConfigurationChange,
            object: engine,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor in self?.handleConfigurationChange() }
        }
        routeChangeObserver = NotificationCenter.default.addObserver(
            forName: AVAudioSession.routeChangeNotification,
            object: nil,
            queue: .main
        ) { [weak self] note in
            Task { @MainActor in self?.handleRouteChange(note) }
        }
    }

    private func handleInterruption(_ note: Notification) {
        guard let userInfo = note.userInfo,
              let typeValue = userInfo[AVAudioSessionInterruptionTypeKey] as? UInt,
              let type = AVAudioSession.InterruptionType(rawValue: typeValue) else { return }
        switch type {
        case .began:
            pause(reason: .interruption)
        case .ended:
            let options = (userInfo[AVAudioSessionInterruptionOptionKey] as? UInt).map {
                AVAudioSession.InterruptionOptions(rawValue: $0)
            }
            if options?.contains(.shouldResume) == true {
                resume(reason: .interruptionEnded)
            } else {
                playbackHistoryLog("끼어들기 끝: 이어 듣지 않음")
            }
        @unknown default:
            break
        }
    }

    private func handleConfigurationChange() {
        playbackHistoryLog("출력 설정 바뀜: position=\(self.lastKnownPosition) 에서 다시 건다")
        // 일시정지 중에 켜면 제어 센터가 다시 재생 중으로 바뀐다. 이어 듣기는 resume() 이 켠다.
        if isPlayingIntent { ensureEngineRunning() }
        guard currentFile != nil else { return }
        playIfIntended(schedulePlayable(from: currentIndex, startingSeconds: lastKnownPosition, reason: .outputConfigChanged))
        broadcast()
    }

    private func handleRouteChange(_ note: Notification) {
        guard let userInfo = note.userInfo,
              let reasonValue = userInfo[AVAudioSessionRouteChangeReasonKey] as? UInt,
              let reason = AVAudioSession.RouteChangeReason(rawValue: reasonValue) else { return }
        if reason == .oldDeviceUnavailable {
            pause(reason: .headphoneUnplugged)
        }
    }

    // MARK: - Remote commands

    private func wireRemoteCommands() {
        nowPlaying.onPlay = { [weak self] in self?.resume(reason: .remote) }
        nowPlaying.onPause = { [weak self] in self?.pause(reason: .remote) }
        nowPlaying.onTogglePlayPause = { [weak self] in
            guard let self else { return }
            if self.playerNode.isPlaying {
                self.pause(reason: .remote)
            } else {
                self.resume(reason: .remote)
            }
        }
        nowPlaying.onNext = { [weak self] in self?.next(reason: .remoteNext) }
        nowPlaying.onPrevious = { [weak self] in self?.previous(reason: .remotePrevious) }
        nowPlaying.onSeek = { [weak self] seconds in self?.seek(seconds: seconds) }
    }

    private func logPlayState(isPlaying: Bool, reason: PlaybackLogReason, mediaId: Int? = nil) {
        SwiftAppLogKt.swiftPlaybackStateLog(
            isPlaying: isPlaying,
            mediaId: (mediaId ?? currentItem?.id).map(String.init),
            reason: reason.rawValue
        )
    }

    // MARK: - Time tracking

    private var currentTimeInItem: TimeInterval {
        guard engine.isRunning,
              let file = currentFile,
              let nodeTime = playerNode.lastRenderTime,
              let playerTime = playerNode.playerTime(forNodeTime: nodeTime),
              playerTime.sampleRate > 0 else {
            return lastKnownPosition
        }
        let elapsedInSegment = Double(playerTime.sampleTime) / playerTime.sampleRate
        let total = currentItemBaseOffset + max(0, elapsedInSegment)
        let duration = Double(file.length) / file.processingFormat.sampleRate
        return min(total, duration)
    }

    // MARK: - Broadcast

    private func startBroadcastTimer() {
        let timer = DispatchSource.makeTimerSource(queue: .main)
        timer.schedule(deadline: .now() + 0.5, repeating: 0.5)
        timer.setEventHandler { [weak self] in
            self?.broadcast()
        }
        timer.resume()
        broadcastTimer = timer
    }

    private func broadcast() {
        let snapshot = currentSnapshot()
        lastKnownPosition = snapshot.positionSeconds
        // 엔진이 알림 없이 꺼진 것도 다음 주기에 잡는다.
        let isSounding = snapshot.isPlaying && engine.isRunning
        if isSounding != lastNotifiedSounding {
            lastNotifiedSounding = isSounding
            SwiftListeningRecordKt.swiftListeningSoundingChanged(isSounding: isSounding)
        }
        nowPlaying.update(snapshot: snapshot)
        for continuation in continuations.values {
            continuation.yield(snapshot)
        }
    }

    private func currentSnapshot() -> MediaControllerSnapshot {
        let item = currentItem
        let isPlaying = isPlayingNow
        let position = currentTimeInItem
        let duration: Double = {
            if let file = currentFile, file.processingFormat.sampleRate > 0 {
                return Double(file.length) / file.processingFormat.sampleRate
            }
            return Double(item?.durationSeconds ?? 0)
        }()
        return MediaControllerSnapshot(
            currentPlaylistId: currentPlaylistId,
            currentMediaId: item?.id,
            title: item?.title ?? "",
            artist: item?.artist ?? "",
            artworkURL: item?.artworkURL,
            isPlaying: isPlaying,
            positionSeconds: position,
            durationSeconds: duration,
            playbackSpeed: currentSpeed,
            playbackPitchSemitone: currentPitchSemitone
        )
    }
}
