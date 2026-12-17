package com.kintmin.domain.playback.usecase

import com.kintmin.domain.audio_media.model.AudioFile
import com.kintmin.domain.audio_media.model.AudioMedia
import io.mockk.mockk
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class FetchSleepTimerAnnouncementOptionsFlowUseCaseTest {

    private val useCase = FetchSleepTimerAnnouncementOptionsFlowUseCase(mockk(), mockk(), mockk())

    private fun audioMedia(id: Int, audioDuration: Duration?) = AudioMedia(
        id = id,
        source = "source",
        name = "name$id",
        artist = "artist",
        description = "",
        audioDuration = audioDuration,
        audioFile = AudioFile.App("/audio$id.m4a"),
        imageFileFullPath = null,
        createdTime = LocalDateTime(2026, 1, 1, 0, 0),
    )

    private val shortMedia = audioMedia(id = 1, audioDuration = 10.seconds)
    private val longMedia = audioMedia(id = 2, audioDuration = 5.seconds * 60)
    private val unknownLengthMedia = audioMedia(id = 3, audioDuration = null)
    private val secretMedia = audioMedia(id = 4, audioDuration = 10.seconds)

    private fun resolve(
        savedId: Int?,
        generalList: List<AudioMedia> = emptyList(),
        secretList: List<AudioMedia> = emptyList(),
        isSecretModeEnabled: Boolean = false,
    ) = useCase.resolve(savedId, generalList, secretList, isSecretModeEnabled)

    @Test
    fun `길이를 아는 음원만 고를 수 있게 남는다`() {
        val options = resolve(savedId = null, generalList = listOf(shortMedia, longMedia, unknownLengthMedia))

        assertEquals(listOf(shortMedia, longMedia), options.generalSelectable)
    }

    @Test
    fun `고른 음원이 후보에 있으면 그것이 선택이다`() {
        val options = resolve(savedId = 1, generalList = listOf(shortMedia, longMedia))

        assertEquals(shortMedia, options.selected)
    }

    @Test
    fun `고른 음원이 지워지면 선택이 없어진다`() {
        val options = resolve(savedId = 1, generalList = listOf(longMedia))

        assertNull(options.selected)
    }

    @Test
    fun `고른 음원의 길이를 알 수 없게 되면 선택이 없어진다`() {
        val lengthLost = audioMedia(id = 1, audioDuration = null)

        val options = resolve(savedId = 1, generalList = listOf(lengthLost))

        assertNull(options.selected)
    }

    @Test
    fun `비밀모드가 꺼져 있으면 비밀 곡을 고를 수 없다`() {
        val options = resolve(savedId = null, generalList = listOf(shortMedia), secretList = listOf(secretMedia))

        assertEquals(emptyList<AudioMedia>(), options.secretSelectable)
        assertFalse(secretMedia in options.generalSelectable)
    }

    @Test
    fun `비밀모드가 켜져 있으면 비밀 곡을 따로 고를 수 있다`() {
        val options = resolve(
            savedId = null,
            generalList = listOf(shortMedia),
            secretList = listOf(secretMedia),
            isSecretModeEnabled = true,
        )

        assertEquals(listOf(secretMedia), options.secretSelectable)
        assertEquals(listOf(shortMedia), options.generalSelectable)
    }

    @Test
    fun `비밀모드에서 고른 비밀 곡은 꺼진 뒤에도 틀지만 이름은 가린다`() {
        val off = resolve(savedId = 4, secretList = listOf(secretMedia))
        val on = resolve(savedId = 4, secretList = listOf(secretMedia), isSecretModeEnabled = true)

        assertEquals(secretMedia, off.selected)
        assertTrue(off.isSelectedHidden)
        assertFalse(on.isSelectedHidden)
    }
}
