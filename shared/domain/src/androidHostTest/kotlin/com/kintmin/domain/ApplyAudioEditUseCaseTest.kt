package com.kintmin.domain

import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.audio_edit.repository.AudioEditRepository
import com.kintmin.domain.audio_edit.usecase.ApplyAudioEditUseCase
import com.kintmin.domain.audio_edit.model.EmptyAudioEditSegment
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.log.AppLog
import io.mockk.Runs
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

class ApplyAudioEditUseCaseTest {

    private val audioEditRepository: AudioEditRepository = mockk()
    private val appLog: AppLog = mockk(relaxed = true)

    private lateinit var applyAudioEditUseCase: ApplyAudioEditUseCase

    private companion object {

        const val AUDIO_MEDIA_ID = 1
        const val ORIGIN_DURATION_MS = 300_000L
    }

    private val editedAudioMedia = AudioMedia(
        id = AUDIO_MEDIA_ID,
        source = "https://example.com/origin",
        name = "원본 음원",
        artist = "아티스트",
        description = "",
        audioDuration = 300.seconds,
        audioFileFullPath = "/audio/origin.m4a",
        imageFileFullPath = null,
        editedAudioFileFullPath = "/audio/edited.m4a",
        editedAudioDuration = 120.seconds,
        createdTime = LocalDateTime(2026, 10, 30, 0, 0),
    )

    @Before
    fun setup() {
        every { audioEditRepository.reserveSaving(any()) } returns true
        every { audioEditRepository.releaseSaving(any()) } just Runs
        applyAudioEditUseCase = ApplyAudioEditUseCase(
            audioEditRepository = audioEditRepository,
            appLog = appLog,
        )
    }

    @After
    fun tearDown() {
        clearMocks(audioEditRepository, appLog)
    }

    @Test
    fun `소리 조각이 없으면 리포지토리를 호출하지 않고 실패한다`() = runTest {
        val result = applyAudioEditUseCase(
            audioMediaId = AUDIO_MEDIA_ID,
            timeline = AudioEditTimeline.initial(ORIGIN_DURATION_MS).delete(0),
        )

        assert(result.exceptionOrNull() is EmptyAudioEditSegment)
        coVerify(inverse = true) { audioEditRepository.applyEditedAudio(any(), any()) }
    }

    @Test
    fun `무음 조각만 있으면 리포지토리를 호출하지 않고 실패한다`() = runTest {
        val result = applyAudioEditUseCase(
            audioMediaId = AUDIO_MEDIA_ID,
            // 조각을 모두 지우고 끝 표시만 늘리면 무음만 남는다
            timeline = AudioEditTimeline.initial(ORIGIN_DURATION_MS).delete(0).withEnd(ORIGIN_DURATION_MS + 10_000),
        )

        assert(result.exceptionOrNull() is EmptyAudioEditSegment)
        coVerify(inverse = true) { audioEditRepository.applyEditedAudio(any(), any()) }
    }

    @Test
    fun `적용 실패를 그대로 전달한다`() = runTest {
        val timeline = AudioEditTimeline.initial(ORIGIN_DURATION_MS).split(1_000)
        coEvery {
            audioEditRepository.applyEditedAudio(AUDIO_MEDIA_ID, timeline)
        } returns Result.failure(Exception("렌더 실패"))

        val result = applyAudioEditUseCase(
            audioMediaId = AUDIO_MEDIA_ID,
            timeline = timeline,
        )

        assert(result.isFailure)
    }

    @Test
    fun `적용하는 동안 저장 중으로 표시하고 끝나면 푼다`() = runTest {
        val timeline = AudioEditTimeline.initial(ORIGIN_DURATION_MS).split(1_000)
        coEvery {
            audioEditRepository.applyEditedAudio(AUDIO_MEDIA_ID, timeline)
        } returns Result.success(editedAudioMedia)

        applyAudioEditUseCase(audioMediaId = AUDIO_MEDIA_ID, timeline = timeline)

        coVerifyOrder {
            audioEditRepository.reserveSaving(AUDIO_MEDIA_ID)
            audioEditRepository.applyEditedAudio(AUDIO_MEDIA_ID, timeline)
            audioEditRepository.releaseSaving(AUDIO_MEDIA_ID)
        }
    }

    @Test
    fun `리포지토리에 닿기 전에 실패해도 저장 중 표시를 푼다`() = runTest {
        applyAudioEditUseCase(
            audioMediaId = AUDIO_MEDIA_ID,
            timeline = AudioEditTimeline.initial(ORIGIN_DURATION_MS).delete(0),
        )

        verify(exactly = 1) { audioEditRepository.releaseSaving(AUDIO_MEDIA_ID) }
    }
}
