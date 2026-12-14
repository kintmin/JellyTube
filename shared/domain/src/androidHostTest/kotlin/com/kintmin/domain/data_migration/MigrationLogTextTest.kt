package com.kintmin.domain.data_migration

import com.kintmin.domain.data_migration.model.MigrationAudioMedia
import com.kintmin.domain.data_migration.model.MigrationFailure
import com.kintmin.domain.data_migration.model.MigrationFailureReason
import com.kintmin.domain.data_migration.model.MigrationSummary
import com.kintmin.log.HIDDEN_TEXT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MigrationLogTextTest {

    @Test
    fun `곡은 이름과 원본 주소와 파일 정보를 싣고 비밀 곡이면 이름과 주소를 가린다`() {
        val audio = MigrationAudioMedia(
            id = 1,
            source = "https://y/1",
            name = "곡",
            artist = "",
            description = "",
            rawAudioDurationSeconds = 200,
            audioFileName = "a.webm",
            imageFileName = null,
            lyricFileName = null,
            tjKaraokeNumber = null,
            editedAudioFileName = null,
            editedAudioDurationSeconds = null,
            createdTimeMillis = 0,
        )

        assertEquals("name=곡 source=https://y/1 ext=webm duration=200s size=10", audio.logText(emptySet(), sizeBytes = 10))
        assertEquals("name=$HIDDEN_TEXT source=$HIDDEN_TEXT ext=webm duration=200s", audio.logText(setOf(1)))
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
