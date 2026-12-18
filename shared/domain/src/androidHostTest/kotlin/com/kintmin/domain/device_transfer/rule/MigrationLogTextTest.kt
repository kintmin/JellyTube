package com.kintmin.domain.device_transfer.rule

import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationFailure
import com.kintmin.domain.device_transfer.model.MigrationFailureReason
import com.kintmin.domain.device_transfer.model.MigrationSummary
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationLogTextTest {

    private val audio = MigrationAudioMedia(
        id = 1,
        source = "https://y/secret",
        name = "나만 듣는 노래",
        artist = "",
        description = "",
        rawAudioDurationSeconds = 200,
        audioFile = MigrationAudioFile.App("a.webm"),
        imageFileName = null,
        lyricFileName = null,
        tjKaraokeNumber = null,
        editedAudioFileName = null,
        editedAudioDurationSeconds = null,
        createdTimeMillis = 0,
    )

    @Test
    fun `비밀이 아닌 곡이면 로그에 이름과 원본 주소를 싣는다`() {
        val text = audio.logText(emptySet())

        assertTrue(text, "나만 듣는 노래" in text)
        assertTrue(text, "https://y/secret" in text)
    }

    @Test
    fun `비밀 곡이면 로그에 이름과 원본 주소를 싣지 않는다`() {
        val text = audio.logText(setOf(1))

        assertFalse(text, "나만 듣는 노래" in text)
        assertFalse(text, "https://y/secret" in text)
    }

    @Test
    fun `요약에는 실패한 곡 이름을 싣지 않는다`() {
        val summary = MigrationSummary(
            newAudioMediaCount = 3,
            newPlaylistCount = 1,
            redownloadedCount = 0,
            failures = listOf(
                MigrationFailure("드라이브 곡", MigrationFailureReason.TRANSFER_FAILED),
                MigrationFailure("운동 곡", MigrationFailureReason.TRANSFER_FAILED),
            ),
        )

        val text = summary.logText()

        assertFalse(text, "드라이브 곡" in text)
        assertFalse(text, "운동 곡" in text)
    }
}
