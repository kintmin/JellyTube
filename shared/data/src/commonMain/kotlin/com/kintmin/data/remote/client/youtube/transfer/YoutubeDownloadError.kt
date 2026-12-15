package com.kintmin.data.remote.client.youtube.transfer

import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.audio_media.model.MediaDownloadException

/**
 * 추출기와 전송(Swift 다운로더 포함)의 오류는 문구로만 온다. 원인을 가린 것만 도메인 예외로 바꾸고
 * 모르는 것은 그대로 둔다 — 감싸면 수집기에서 서로 다른 실패가 한 이슈로 묶인다.
 *
 * **위에서부터 본다.** 유튜브는 저작권·지역 제한도 "Video unavailable" 뒤에 사유를 붙여 내므로 사유가
 * 구체적인 쪽이 먼저다.
 *
 * **사유가 붙지 않은 "Video unavailable" 은 규칙에 넣지 않는다.** IP·봇 차단이나 player 응답이 일시적으로
 * 비었을 때도 같은 문구만 오므로, 영구 실패로 가리면 다시 하면 받아지는 곡까지 재시도가 막힌다.
 */
internal object YoutubeDownloadError {

    private val rules: List<Pair<DownloadFailureCause, List<String>>> = listOf(
        DownloadFailureCause.AGE_RESTRICTED to listOf("confirm your age", "age-restricted", "inappropriate for some users"),
        DownloadFailureCause.BOT_CHECK to listOf("not a bot", "HTTP Error 429", "HTTP 429"),
        DownloadFailureCause.MEMBERS_ONLY to listOf("members-only", "Join this channel", "channel's members", "requires payment"),
        // 문구를 한 토막으로 줄이지 않는다. "copyright" 나 "has been terminated" 는 끊긴 연결을 알리는
        // 전송 오류에도 섞여, 다시 하면 받아지는 곡을 영구 실패로 뒤집는다.
        DownloadFailureCause.COPYRIGHT to listOf("copyright claim", "copyright grounds"),
        DownloadFailureCause.ACCOUNT_TERMINATED to listOf("account associated with this video has been terminated"),
        DownloadFailureCause.REGION_BLOCKED to listOf("not available in your country", "available in your country", "geo restriction", "geo-restricted"),
        DownloadFailureCause.PRIVATE to listOf("Private video", "This video is private"),
        DownloadFailureCause.REMOVED to listOf(
            "removed by the uploader",
            "no longer available",
            "This video does not exist",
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
            // Ktor 와 Android 의 연결 실패
            "timeout has expired",
            "Unable to resolve host",
            "Failed to connect",
            "Software caused connection abort",
        ),
    )

    fun classify(error: Throwable): Throwable {
        val message = error.message ?: return error
        val cause = rules.firstOrNull { (_, phrases) -> phrases.any { message.contains(it, ignoreCase = true) } }?.first
            ?: return error
        return MediaDownloadException(cause, error)
    }
}
