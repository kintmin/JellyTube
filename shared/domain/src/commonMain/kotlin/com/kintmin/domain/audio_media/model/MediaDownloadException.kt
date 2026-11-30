package com.kintmin.domain.audio_media.model

/**
 * 받지 못한 원인을 가린 실패. 원인을 모르는 실패는 이것으로 감싸지 않고 그대로 올라온다.
 *
 * **원문을 메시지에 이어 붙인다.** 로그와 수집기는 최상위 메시지만 찍어서, 원문을 [cause] 에만 두면
 * 가린 실패의 원문이 앱 로그에서 사라진다.
 */
class MediaDownloadException(
    val failureCause: DownloadFailureCause,
    cause: Throwable? = null,
) : Exception("받지 못함: $failureCause" + (cause?.message?.let { " / $it" } ?: ""), cause)

val Throwable.downloadFailureCause: DownloadFailureCause
    get() = (this as? MediaDownloadException)?.failureCause ?: DownloadFailureCause.UNKNOWN
