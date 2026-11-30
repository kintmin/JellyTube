import MediaPlayer
import UIKit
import os
import shared

private let npLog = Logger(subsystem: "com.kintmin.JellyTubeIos", category: "NowPlaying")

@MainActor
final class NowPlayingCoordinator {
    var onPlay: (() -> Void)?
    var onPause: (() -> Void)?
    var onTogglePlayPause: (() -> Void)?
    var onNext: (() -> Void)?
    var onPrevious: (() -> Void)?
    var onSeek: ((Double) -> Void)?

    private var didConfigureCommands = false
    private var cachedArtworkURL: URL?
    private var cachedArtwork: MPMediaItemArtwork?

    func configureCommandsIfNeeded() {
        guard !didConfigureCommands else { return }
        didConfigureCommands = true

        let center = MPRemoteCommandCenter.shared()

        // 받은 명령을 먼저 남긴다. 상태가 안 바뀐 채 무시된 명령(빈 큐 등)은 상태 줄이 없어 이 줄만 증거다.
        center.playCommand.isEnabled = true
        center.playCommand.addTarget { [weak self] _ in
            SwiftAppLogKt.swiftPlaybackLog(message: "리모컨 명령: 재생")
            self?.onPlay?()
            return .success
        }
        center.pauseCommand.isEnabled = true
        center.pauseCommand.addTarget { [weak self] _ in
            SwiftAppLogKt.swiftPlaybackLog(message: "리모컨 명령: 일시정지")
            self?.onPause?()
            return .success
        }
        center.togglePlayPauseCommand.isEnabled = true
        center.togglePlayPauseCommand.addTarget { [weak self] _ in
            SwiftAppLogKt.swiftPlaybackLog(message: "리모컨 명령: 재생/일시정지")
            self?.onTogglePlayPause?()
            return .success
        }
        center.nextTrackCommand.isEnabled = true
        center.nextTrackCommand.addTarget { [weak self] _ in
            SwiftAppLogKt.swiftPlaybackLog(message: "리모컨 명령: 다음 곡")
            self?.onNext?()
            return .success
        }
        center.previousTrackCommand.isEnabled = true
        center.previousTrackCommand.addTarget { [weak self] _ in
            SwiftAppLogKt.swiftPlaybackLog(message: "리모컨 명령: 이전 곡")
            self?.onPrevious?()
            return .success
        }
        center.changePlaybackPositionCommand.isEnabled = true
        center.changePlaybackPositionCommand.addTarget { [weak self] event in
            guard let event = event as? MPChangePlaybackPositionCommandEvent else {
                return .commandFailed
            }
            SwiftAppLogKt.swiftPlaybackLog(message: "리모컨 구간 이동: position=\(event.positionTime)")
            self?.onSeek?(event.positionTime)
            return .success
        }

        npLog.info("remote commands registered")
    }

    func update(snapshot: MediaControllerSnapshot) {
        guard snapshot.currentMediaId != nil else {
            clear()
            return
        }

        var info: [String: Any] = [
            MPMediaItemPropertyTitle: snapshot.title,
            MPMediaItemPropertyArtist: snapshot.artist,
            MPNowPlayingInfoPropertyElapsedPlaybackTime: snapshot.positionSeconds,
            MPMediaItemPropertyPlaybackDuration: snapshot.durationSeconds,
            MPNowPlayingInfoPropertyPlaybackRate: snapshot.isPlaying ? 1.0 : 0.0,
            MPNowPlayingInfoPropertyMediaType: MPNowPlayingInfoMediaType.audio.rawValue,
        ]

        if let artwork = resolveArtwork(url: snapshot.artworkURL) {
            info[MPMediaItemPropertyArtwork] = artwork
        }

        MPNowPlayingInfoCenter.default().nowPlayingInfo = info
    }

    func clear() {
        MPNowPlayingInfoCenter.default().nowPlayingInfo = nil
        cachedArtworkURL = nil
        cachedArtwork = nil
    }

    // 앨범아트는 매 브로드캐스트(0.5s)마다 요청되므로 URL이 바뀌지 않으면 재사용한다.
    private func resolveArtwork(url: URL?) -> MPMediaItemArtwork? {
        guard let url else {
            cachedArtworkURL = nil
            cachedArtwork = nil
            return nil
        }
        if cachedArtworkURL == url, let cached = cachedArtwork {
            return cached
        }
        guard let image = UIImage(contentsOfFile: url.path) else {
            cachedArtworkURL = nil
            cachedArtwork = nil
            return nil
        }
        let artwork = MPMediaItemArtwork(boundsSize: image.size) { _ in image }
        cachedArtworkURL = url
        cachedArtwork = artwork
        return artwork
    }
}
