package com.kintmin.domain.playlist_download.model

import com.kintmin.domain.audio_media.model.DownloadFailureCause

/**
 * [isRetryable] 은 [cause] 만으로 정해지지 않는다. 목록에서 이미 못 받는다고 나온 곡은 받기 대상에
 * 들어가지도 않아 사유가 무엇이든 다시 받아도 그대로다 — 받기 단계에서 실패한 곡만 재시도 대상이다.
 */
data class PlaylistDownloadFailure(
    val title: String,
    val cause: DownloadFailureCause,
    val isRetryable: Boolean,
)
