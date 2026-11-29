package com.kintmin.data.python_bridge

import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.audio_media.model.MediaDownloadException

/**
 * 브릿지는 yt-dlp 와 Swift 다운로더의 오류를 문구로만 넘긴다. 원인을 가린 것만 도메인 예외로 바꾸고
 * 모르는 것은 그대로 둔다 — 감싸면 수집기에서 서로 다른 실패가 한 이슈로 묶인다.
 *
 * **위에서부터 본다.** 유튜브는 저작권·지역 제한도 "Video unavailable" 뒤에 사유를 붙여 내므로 사유가
 * 구체적인 쪽이 먼저다.
 */
internal object YtDlpError {

    private val rules: List<Pair<DownloadFailureCause, List<String>>> = listOf(
        DownloadFailureCause.AGE_RESTRICTED to listOf("confirm your age", "age-restricted", "inappropriate for some users"),
        DownloadFailureCause.BOT_CHECK to listOf("not a bot", "HTTP Error 429", "HTTP 429"),
        DownloadFailureCause.MEMBERS_ONLY to listOf("members-only", "Join this channel", "channel's members", "requires payment"),
        DownloadFailureCause.COPYRIGHT to listOf("copyright"),
        DownloadFailureCause.ACCOUNT_TERMINATED to listOf("account associated with this video has been terminated", "has been terminated"),
        DownloadFailureCause.REGION_BLOCKED to listOf("not available in your country", "available in your country", "geo restriction", "geo-restricted"),
        DownloadFailureCause.PRIVATE to listOf("Private video", "This video is private"),
        DownloadFailureCause.REMOVED to listOf(
            "removed by the uploader",
            "no longer available",
            "This video does not exist",
            "Video unavailable",
            "This video is unavailable",
        ),
        DownloadFailureCause.FORBIDDEN to listOf("HTTP Error 403", "HTTP 403", "403: Forbidden"),
        DownloadFailureCause.NETWORK to listOf(
            "Unable to download webpage",
            "timed out",
            "Temporary failure in name resolution",
            "Name or service not known",
            "Network is unreachable",
            "Connection reset",
            "Connection refused",
            "Internet connection appears to be offline",
        ),
    )

    fun classify(error: Throwable): Throwable {
        val message = error.message ?: return error
        val cause = rules.firstOrNull { (_, phrases) -> phrases.any { message.contains(it, ignoreCase = true) } }?.first
            ?: return error
        return MediaDownloadException(cause, error)
    }
}
