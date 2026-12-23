package com.kintmin.presentation.port.background_work

import com.kintmin.domain.audio_media.model.AlreadyDownloadedMedia
import com.kintmin.domain.audio_media.model.AlreadyDownloadingMedia
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.presentation.deeplink.DeepLinkParser
import com.kintmin.presentation.navigation.NavigationEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkResultNoticeTest {

    private fun destinationOf(notice: WorkResultNotice): NavigationEvent? =
        notice.deepLink?.let { DeepLinkParser.parse(it).last() }

    @Test
    fun `다운로드가 끝나면 받은 재생목록의 그 곡으로 간다`() {
        val notice = WorkResultNotice.Download.Success(artist = "가수", name = "곡", playlistId = 3, audioMediaId = 7)

        assertEquals(
            NavigationEvent.NavigateToPlaylistContent(playlistId = 3, focusAudioMediaId = 7),
            destinationOf(notice),
        )
    }

    @Test
    fun `실패 알림은 앱 로그로 간다`() {
        listOf(
            WorkResultNotice.Download.Failure,
            WorkResultNotice.LyricsVariantCreation.Failure(LyricsVariant.TRANSLITERATION),
            WorkResultNotice.AnomalyCheck.Failure,
            WorkResultNotice.AudioEditSave.Failure,
            WorkResultNotice.MelodySave.Failure,
        ).forEach { notice ->
            assertEquals(NavigationEvent.NavigateToSettingAppLog, destinationOf(notice))
        }
    }

    @Test
    fun `이미 있거나 받는 중인 곡이라 받지 않았으면 실패로 알리지 않는다`() {
        assertNull(WorkResultNotice.Download.failureOf(AlreadyDownloadedMedia()))
        assertNull(WorkResultNotice.Download.failureOf(AlreadyDownloadingMedia()))
        assertEquals(WorkResultNotice.Download.Failure, WorkResultNotice.Download.failureOf(IllegalStateException("429")))
    }
}
