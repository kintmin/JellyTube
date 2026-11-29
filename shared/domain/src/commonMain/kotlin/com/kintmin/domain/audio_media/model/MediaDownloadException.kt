package com.kintmin.domain.audio_media.model

/** 받지 못한 원인을 가린 실패. 원인을 모르는 실패는 이것으로 감싸지 않고 그대로 올라온다. */
class MediaDownloadException(
    val failureCause: DownloadFailureCause,
    cause: Throwable? = null,
) : Exception("받지 못함: $failureCause", cause)

val Throwable.downloadFailureCause: DownloadFailureCause
    get() = (this as? MediaDownloadException)?.failureCause ?: DownloadFailureCause.UNKNOWN
