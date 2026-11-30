import Foundation

/// 재생 기록에 다는 이유. 이 엔진의 호출 자리를 가리키고, Media3 의 reason 과 1:1 이 아니다.
enum PlaybackLogReason: String {
    case playlistStart = "재생목록 시작"
    case autoAdvance = "다음 곡 자동"
    case next = "다음 곡"
    case previous = "이전 곡"
    case remoteNext = "리모컨 다음 곡"
    case remotePrevious = "리모컨 이전 곡"
    case seek = "구간 이동"
    case removedCurrent = "듣던 곡 삭제"
    case replaced = "곡 교체"
    case outputConfigChanged = "출력 설정 변경"
    case user = "사용자"
    case remote = "리모컨"
    case interruption = "끼어들기"
    case interruptionEnded = "끼어들기 끝"
    case headphoneUnplugged = "이어폰 빠짐"
    case queueEnd = "큐 끝"
    case queueCleared = "큐 비움"
    case noPlayableItem = "걸 수 있는 곡 없음"
}

struct MediaControllerItem: Identifiable, Equatable, Sendable {
    let id: Int
    let title: String
    let description: String
    let artist: String
    let fileURL: URL
    let artworkURL: URL?
    let durationSeconds: Int?
}

struct MediaControllerSnapshot: Equatable, Sendable {
    let currentPlaylistId: Int?
    let currentMediaId: Int?
    let title: String
    let artist: String
    let artworkURL: URL?
    let isPlaying: Bool
    let positionSeconds: Double
    let durationSeconds: Double
    let playbackSpeed: Float
    let playbackPitchSemitone: Int

    static let empty = MediaControllerSnapshot(
        currentPlaylistId: nil,
        currentMediaId: nil,
        title: "",
        artist: "",
        artworkURL: nil,
        isPlaying: false,
        positionSeconds: 0,
        durationSeconds: 0,
        playbackSpeed: 1.0,
        playbackPitchSemitone: 0
    )
}
