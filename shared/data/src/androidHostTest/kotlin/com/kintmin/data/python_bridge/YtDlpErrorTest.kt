package com.kintmin.data.python_bridge

import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.audio_media.model.downloadFailureCause
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** 문구는 yt-dlp 와 Swift 다운로더가 실제로 내는 것을 그대로 옮겼다. */
class YtDlpErrorTest {

    private fun causeOf(message: String) = YtDlpError.classify(Exception("Download failed: ERROR: [youtube] abc: $message")).downloadFailureCause

    @Test
    fun `영상 쪽 사정은 원인별로 가린다`() {
        assertEquals(DownloadFailureCause.PRIVATE, causeOf("Private video. Sign in if you've been granted access to this video"))
        assertEquals(DownloadFailureCause.REMOVED, causeOf("Video unavailable. This video has been removed by the uploader"))
        assertEquals(DownloadFailureCause.REMOVED, causeOf("Video unavailable. This video is no longer available"))
        assertEquals(
            DownloadFailureCause.COPYRIGHT,
            causeOf("Video unavailable. This video is no longer available due to a copyright claim by SME"),
        )
        assertEquals(
            DownloadFailureCause.ACCOUNT_TERMINATED,
            causeOf("Video unavailable. This video is no longer available because the YouTube account associated with this video has been terminated."),
        )
        assertEquals(
            DownloadFailureCause.AGE_RESTRICTED,
            causeOf("Sign in to confirm your age. This video may be inappropriate for some users."),
        )
        assertEquals(
            DownloadFailureCause.REGION_BLOCKED,
            causeOf("Video unavailable. The uploader has not made this video available in your country"),
        )
        assertEquals(
            DownloadFailureCause.MEMBERS_ONLY,
            causeOf("Join this channel to get access to members-only content like this video, and other exclusive perks."),
        )
    }

    @Test
    fun `요청이 막힌 것은 원인별로 가린다`() {
        assertEquals(DownloadFailureCause.BOT_CHECK, causeOf("Sign in to confirm you’re not a bot. This helps protect our community."))
        assertEquals(DownloadFailureCause.BOT_CHECK, causeOf("HTTP Error 429: Too Many Requests"))
        assertEquals(DownloadFailureCause.FORBIDDEN, causeOf("unable to download video data: HTTP Error 403: Forbidden"))
        assertEquals(DownloadFailureCause.FORBIDDEN, YtDlpError.classify(Exception("음원 주소가 거부됐습니다 (HTTP 403)")).downloadFailureCause)
        assertEquals(
            DownloadFailureCause.NETWORK,
            causeOf("Unable to download webpage: <urlopen error [Errno 7] No address associated with hostname>"),
        )
        assertEquals(DownloadFailureCause.NETWORK, causeOf("Read timed out."))
    }

    @Test
    fun `원인을 모르는 실패는 감싸지 않고 그대로 둔다`() {
        val other = Exception("Download failed: ERROR: [youtube] abc: Requested format is not available")

        assertSame(other, YtDlpError.classify(other))
        assertEquals(DownloadFailureCause.UNKNOWN, other.downloadFailureCause)
    }
}
