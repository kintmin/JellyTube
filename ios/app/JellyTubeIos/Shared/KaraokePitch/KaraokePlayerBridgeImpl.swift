import AVFoundation
import os
import shared

final class KaraokePlayerBridgeImpl: IosKaraokePlayerBridge {
    func createKaraokeEngine(guide: IosGuideToneSource) -> IosKaraokeEngine {
        KaraokeEngine(guide: guide)
    }
}

/// 원곡과 가이드음을 한 엔진의 렌더 시계에 묶는다. 원곡을 시작할 엔진 샘플 시각을 정해 두고 가이드음은 그
/// 시각부터 세므로, 출력 지연과 상관없이 박자가 맞는다. 가이드음 렌더 블록만 오디오 스레드이고 나머지는 메인 스레드다.
final class KaraokeEngine: IosKaraokeEngine {

    private let guide: IosGuideToneSource
    private let engine = AVAudioEngine()
    private let player = AVAudioPlayerNode()
    private let previewPlayer = AVAudioPlayerNode()
    private let clock = GuideClock()
    private var guideNode: AVAudioSourceNode?
    private var previewFormat: AVAudioFormat?
    private var file: AVAudioFile?
    private var durationMs: Int64 = 0
    private var playing = false
    /// 원곡을 시작할 엔진 샘플 시각([startSample])이 정해졌는가.
    private var anchored = false
    private var startSample: AVAudioFramePosition = 0
    private var startMs: Int64 = 0
    private var pausedMs: Int64 = 0
    /// 멈추거나 다시 시작할 때마다 올려, 지난 재생의 끝 알림과 시작 재시도를 버린다.
    private var generation = 0
    private var observers: [NSObjectProtocol] = []

    init(guide: IosGuideToneSource) {
        self.guide = guide
        activateSession()
        engine.attach(player)
        engine.attach(previewPlayer)
        attachGuide()
        let center = NotificationCenter.default
        // 이어폰을 빼거나 전화가 오면 엔진이 멈춘다. 그 자리에서 멈춘 것으로 맞추고, 출력 샘플레이트가 바뀌었을 수
        // 있어 가이드음 노드를 새로 단다.
        observers.append(center.addObserver(
            forName: .AVAudioEngineConfigurationChange, object: engine, queue: .main
        ) { [weak self] _ in
            self?.pauseKaraoke()
            self?.attachGuide()
        })
        observers.append(center.addObserver(
            forName: AVAudioSession.interruptionNotification, object: nil, queue: .main
        ) { [weak self] _ in
            self?.pauseKaraoke()
        })
    }

    func openKaraokeAudio(path: String) -> Bool {
        guard let opened = try? AVAudioFile(forReading: URL(fileURLWithPath: path)) else { return false }
        stopPlayer()
        engine.connect(player, to: engine.mainMixerNode, format: opened.processingFormat)
        file = opened
        durationMs = Int64(Double(opened.length) / opened.processingFormat.sampleRate * 1000)
        pausedMs = 0
        return true
    }

    func playKaraoke(fromMs: Int64) {
        guard let file else { return }
        stopPlayer()
        let from = min(max(0, fromMs), durationMs)
        pausedMs = from
        let startFrame = AVAudioFramePosition(Double(from) / 1000 * file.processingFormat.sampleRate)
        let remaining = file.length - startFrame
        guard remaining > 0, startEngine() else { return }
        // 렌더 시각을 기다리는 동안에도 재생 중이어야 멈춤이 그 기다림을 끊는다.
        playing = true
        startWhenRendering(file: file, startFrame: startFrame, frameCount: remaining, fromMs: from)
    }

    private func startWhenRendering(
        file: AVAudioFile, startFrame: AVAudioFramePosition, frameCount: AVAudioFramePosition, fromMs: Int64
    ) {
        let current = generation
        guard let now = freshRenderTime() else {
            // 엔진을 막 켜 아직 새 렌더 시각이 없다.
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.02) { [weak self] in
                guard let self, self.generation == current else { return }
                self.startWhenRendering(file: file, startFrame: startFrame, frameCount: frameCount, fromMs: fromMs)
            }
            return
        }
        let outputRate = now.sampleRate
        let start = now.sampleTime + AVAudioFramePosition(Self.startLeadSeconds * outputRate)
        player.scheduleSegment(
            file, startingFrame: startFrame, frameCount: AVAudioFrameCount(frameCount), at: nil,
            completionCallbackType: .dataPlayedBack
        ) { [weak self] _ in
            DispatchQueue.main.async {
                guard let self, self.generation == current else { return }
                self.stopPlayer()
                self.pausedMs = self.durationMs
            }
        }
        player.play(at: AVAudioTime(sampleTime: start, atRate: outputRate))
        startSample = start
        startMs = fromMs
        anchored = true
        clock.start(sample: start, songFrame: AVAudioFramePosition(Double(fromMs) / 1000 * outputRate))
    }

    func pauseKaraoke() {
        guard playing else { return }
        pausedMs = karaokePositionMs()
        stopPlayer()
        engine.pause()
    }

    func seekKaraoke(positionMs: Int64) {
        if playing {
            playKaraoke(fromMs: positionMs)
        } else {
            pausedMs = min(max(0, positionMs), durationMs)
        }
    }

    func karaokePositionMs() -> Int64 {
        guard file != nil else { return -1 }
        guard anchored, let now = engine.outputNode.lastRenderTime, now.isSampleTimeValid else { return pausedMs }
        // 렌더 시각은 들리는 시각보다 출력 지연만큼 앞선다.
        let seconds = Double(now.sampleTime - startSample) / now.sampleRate - engine.outputNode.presentationLatency
        return min(durationMs, startMs + max(0, Int64(seconds * 1000)))
    }

    func isKaraokePlaying() -> Bool {
        playing
    }

    func setKaraokeOriginalVolume(volume: Float) {
        player.volume = volume
    }

    func playKaraokePreview(samples: KotlinFloatArray, sampleRate: Int32) {
        guard let format = AVAudioFormat(standardFormatWithSampleRate: Double(sampleRate), channels: 1),
              let buffer = AVAudioPCMBuffer(pcmFormat: format, frameCapacity: AVAudioFrameCount(samples.size))
        else { return }
        buffer.frameLength = buffer.frameCapacity
        let channel = buffer.floatChannelData![0]
        for i in 0..<Int(samples.size) {
            channel[i] = samples.get(index: Int32(i))
        }
        if previewFormat != format {
            engine.connect(previewPlayer, to: engine.mainMixerNode, format: format)
            previewFormat = format
        }
        guard startEngine() else { return }
        previewPlayer.stop()
        previewPlayer.scheduleBuffer(buffer, at: nil)
        previewPlayer.play()
    }

    func releaseKaraokeEngine() {
        observers.forEach(NotificationCenter.default.removeObserver)
        observers.removeAll()
        stopPlayer()
        previewPlayer.stop()
        engine.stop()
    }

    private func stopPlayer() {
        generation += 1
        playing = false
        anchored = false
        clock.stop()
        player.stop()
    }

    /// 엔진을 다시 켠 직후의 렌더 시각은 멈추기 전 값이라, 원곡 시작 시각의 기준으로 쓰면 멈춰 있던 시간만큼 어긋난다.
    private func freshRenderTime() -> AVAudioTime? {
        guard let now = engine.outputNode.lastRenderTime, now.isSampleTimeValid, now.isHostTimeValid else { return nil }
        let current = mach_absolute_time()
        guard current >= now.hostTime else { return now }
        return AVAudioTime.seconds(forHostTime: current - now.hostTime) < Self.freshRenderSeconds ? now : nil
    }

    private func startEngine() -> Bool {
        if engine.isRunning { return true }
        activateSession()
        engine.prepare()
        return (try? engine.start()) != nil
    }

    private func activateSession() {
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(.playback, mode: .default)
        try? session.setActive(true)
    }

    /// 가이드음은 출력과 같은 샘플레이트로 만들어, 렌더 시각을 원곡의 시작 시각과 같은 단위로 센다.
    private func attachGuide() {
        if let old = guideNode {
            engine.detach(old)
        }
        let rate = engine.outputNode.outputFormat(forBus: 0).sampleRate
        let sampleRate = rate > 0 ? rate : Self.fallbackSampleRate
        guard let format = AVAudioFormat(standardFormatWithSampleRate: sampleRate, channels: 1) else { return }
        let clock = clock
        let guide = guide
        let rateValue = Int32(sampleRate)
        let node = AVAudioSourceNode(format: format) { _, timestamp, frameCount, audioBufferList in
            let buffers = UnsafeMutableAudioBufferListPointer(audioBufferList)
            guard let data = buffers[0].mData else { return noErr }
            if let songFrame = clock.songFrame(atSample: AVAudioFramePosition(timestamp.pointee.mSampleTime)) {
                guide.render(startFrame: songFrame, frameCount: Int32(frameCount), sampleRate: rateValue, out: data)
            } else {
                memset(data, 0, Int(frameCount) * MemoryLayout<Float>.size)
            }
            return noErr
        }
        engine.attach(node)
        engine.connect(node, to: engine.mainMixerNode, format: format)
        guideNode = node
    }

    /// 원곡을 예약하는 데 걸리는 여유. 이보다 짧으면 첫 렌더를 놓쳐 원곡만 늦게 시작한다.
    private static let startLeadSeconds = 0.05
    private static let fallbackSampleRate = 48_000.0
    /// 렌더 주기보다 넉넉히 길게 잡는다. 화면이 꺼지면 OS 가 IO 버퍼를 키워 주기가 100ms 가까이 된다.
    private static let freshRenderSeconds = 0.25
}

/// 메인 스레드가 쓰고 오디오 스레드가 읽는 재생 기준점.
private final class GuideClock: Sendable {

    private struct Anchor {
        var sample: AVAudioFramePosition
        var songFrame: AVAudioFramePosition
    }

    private let anchor = OSAllocatedUnfairLock<Anchor?>(initialState: nil)

    func start(sample: AVAudioFramePosition, songFrame: AVAudioFramePosition) {
        anchor.withLock { $0 = Anchor(sample: sample, songFrame: songFrame) }
    }

    func stop() {
        anchor.withLock { $0 = nil }
    }

    /// 재생 중이 아니면 nil 이다. 시작 시각 전은 음수 프레임이라 가이드음이 무음이다.
    func songFrame(atSample sample: AVAudioFramePosition) -> AVAudioFramePosition? {
        anchor.withLock { anchor in anchor.map { $0.songFrame + (sample - $0.sample) } }
    }
}
