package com.kintmin.domain.audio_media.model

/**
 * 유튜브에서 받지 못한 원인. [isRetryable] 이 false 면 영상 쪽 사정이라 다시 해도 받을 수 없다.
 * 403·봇 확인은 영상이 아니라 요청이 막힌 것이라 서명이 바뀌거나 시간이 지나면 풀린다.
 */
enum class DownloadFailureCause(val isRetryable: Boolean) {
    PRIVATE(isRetryable = false),
    REMOVED(isRetryable = false),
    COPYRIGHT(isRetryable = false),
    ACCOUNT_TERMINATED(isRetryable = false),
    AGE_RESTRICTED(isRetryable = false),
    REGION_BLOCKED(isRetryable = false),
    MEMBERS_ONLY(isRetryable = false),
    BOT_CHECK(isRetryable = true),
    FORBIDDEN(isRetryable = true),
    NETWORK(isRetryable = true),
    UNKNOWN(isRetryable = true),
}
