package com.kintmin.ios

import com.kintmin.domain.listen_history.model.ListenStartReason
import com.kintmin.presentation.app_scope.ListenHistoryRecorder
import com.kintmin.presentation.port.playback.PlaybackController
import org.koin.mp.KoinPlatform

/**
 * Swift 재생 엔진이 들은 기록에 사건을 알리는 자리.
 * 파일명이 Obj-C 클래스명을 정하므로 이 파일 이름을 바꾸면 Swift 호출부가 깨진다.
 *
 * 엔진이 사건을 겪은 그 자리에서 메인 스레드로 부른다 — 기록이 부른 순간의 시각을 쓴다.
 */
fun swiftListeningItemScheduled(mediaId: Int, reason: SwiftScheduleReason) {
    // 리모컨의 이전 버튼은 앱 화면을 거치지 않는다. 곡 처음으로 가면 구간이 시작점으로 되돌려 이전 곡으로
    // 넘어갈 수 없으니 여기서 푼다.
    if (reason.clearsRepeatRange) playbackController()?.clearRepeatRange()
    recorder()?.onItemChanged(mediaId, reason.startReason, reason.restartsIfSame)
}

fun swiftListeningSoundingChanged(isSounding: Boolean) {
    recorder()?.onSoundingChanged(isSounding)
}

fun swiftListeningCleared() {
    recorder()?.onCleared()
}

/** 엔진이 곡을 거는 까닭. 같은 곡이 다시 걸렸을 때 새로 듣기인지가 여기서 갈린다. */
enum class SwiftScheduleReason {
    PLAYLIST_START,

    /** 목록에서 고르거나, 큐가 끝난 뒤 재생을 눌러 처음부터 다시 걸었다. */
    USER_STARTED,
    NEXT,
    PREVIOUS,
    REMOVED_CURRENT,

    /** 곡이 끝나 넘어갔거나, 걸려던 곡을 걸 수 없어 다음 곡으로 밀렸다. */
    AUTO_ADVANCE,
    SEEK,
    REPLACED,
    OUTPUT_CONFIG_CHANGED,
}

internal val SwiftScheduleReason.startReason: ListenStartReason
    get() = when (this) {
        SwiftScheduleReason.AUTO_ADVANCE -> ListenStartReason.AUTO_ADVANCE
        SwiftScheduleReason.PLAYLIST_START,
        SwiftScheduleReason.USER_STARTED,
        SwiftScheduleReason.NEXT,
        SwiftScheduleReason.PREVIOUS,
        SwiftScheduleReason.REMOVED_CURRENT,
        SwiftScheduleReason.SEEK,
        SwiftScheduleReason.REPLACED,
        SwiftScheduleReason.OUTPUT_CONFIG_CHANGED -> ListenStartReason.USER_SELECTED
    }

internal val SwiftScheduleReason.restartsIfSame: Boolean
    get() = when (this) {
        SwiftScheduleReason.PLAYLIST_START,
        SwiftScheduleReason.USER_STARTED,
        SwiftScheduleReason.NEXT,
        SwiftScheduleReason.PREVIOUS,
        SwiftScheduleReason.REMOVED_CURRENT,
        SwiftScheduleReason.AUTO_ADVANCE -> true
        // 듣던 자리를 옮기거나 같은 곡을 다시 걸 뿐이다.
        SwiftScheduleReason.SEEK,
        SwiftScheduleReason.REPLACED,
        SwiftScheduleReason.OUTPUT_CONFIG_CHANGED -> false
    }

internal val SwiftScheduleReason.clearsRepeatRange: Boolean
    get() = this == SwiftScheduleReason.PREVIOUS

private fun playbackController(): PlaybackController? =
    runCatching { KoinPlatform.getKoin().get<PlaybackController>() }.getOrNull()

// 기록 때문에 재생이 죽어선 안 된다. Koin 이 서기 전에 불릴 수 있다.
private fun recorder(): ListenHistoryRecorder? = runCatching { KoinPlatform.getKoin().get<ListenHistoryRecorder>() }.getOrNull()
