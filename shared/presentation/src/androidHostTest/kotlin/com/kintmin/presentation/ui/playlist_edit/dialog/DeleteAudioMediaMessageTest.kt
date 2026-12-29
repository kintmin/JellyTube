package com.kintmin.presentation.ui.playlist_edit.dialog

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteAudioMediaMessageTest {

    private fun String.lineWith(keyword: String): String = lines().single { keyword in it }

    @Test
    fun `기기 곡 하나는 원본이 남는다고만 알린다`() {
        val message = deleteAudioMediaMessage(count = 1, deviceCount = 1, redownloadableCount = 0, audioMediaName = "밤편지")

        assertTrue("밤편지" in message)
        assertTrue(ORIGINAL_KEPT in message)
        assertFalse(NOT_REDOWNLOADABLE in message)
        assertFalse(REDOWNLOAD in message)
    }

    @Test
    fun `모두 기기 곡이면 다시 받으라는 말을 하지 않는다`() {
        val message = deleteAudioMediaMessage(count = 3, deviceCount = 3, redownloadableCount = 0, audioMediaName = null)

        assertTrue(ORIGINAL_KEPT in message)
        assertFalse(NOT_REDOWNLOADABLE in message)
        assertFalse(REDOWNLOAD in message)
    }

    @Test
    fun `섞여 있으면 기기 곡과 다시 받을 수 없는 곡을 각각 센다`() {
        val message = deleteAudioMediaMessage(count = 5, deviceCount = 2, redownloadableCount = 2, audioMediaName = null)

        assertTrue("2곡" in message.lineWith(ORIGINAL_KEPT))
        assertTrue("1곡" in message.lineWith(NOT_REDOWNLOADABLE))
    }

    @Test
    fun `기기 곡과 유튜브 곡만 있으면 다시 다운로드하라고 알린다`() {
        val message = deleteAudioMediaMessage(count = 3, deviceCount = 1, redownloadableCount = 2, audioMediaName = null)

        assertTrue("1곡" in message.lineWith(ORIGINAL_KEPT))
        assertTrue(REDOWNLOAD in message)
        assertFalse(NOT_REDOWNLOADABLE in message)
    }

    @Test
    fun `유튜브 곡이 아닌 앱 곡 하나는 다시 받을 수 없다고 알린다`() {
        val message = deleteAudioMediaMessage(count = 1, deviceCount = 0, redownloadableCount = 0, audioMediaName = "녹음")

        assertTrue("녹음" in message)
        assertTrue(NOT_REDOWNLOADABLE in message)
        assertFalse(ORIGINAL_KEPT in message)
    }

    @Test
    fun `멜로디로 만든 곡이면 프로젝트가 남는지 지워지는지 알린다`() {
        fun messageOf(isSecret: Boolean) = deleteAudioMediaMessage(
            count = 1,
            deviceCount = 0,
            redownloadableCount = 0,
            audioMediaName = "새 멜로디 1",
            melodyProjectCount = 1,
            isSecret = isSecret,
        )

        assertTrue("음악 만들기 탭" in messageOf(isSecret = false).lineWith(PROJECT))
        assertFalse("음악 만들기 탭" in messageOf(isSecret = true).lineWith(PROJECT))
    }

    private companion object {
        const val PROJECT = "프로젝트"
        const val ORIGINAL_KEPT = "원본 파일"
        const val NOT_REDOWNLOADABLE = "다시 받을 수 없"
        const val REDOWNLOAD = "다시 다운로드"
    }
}
