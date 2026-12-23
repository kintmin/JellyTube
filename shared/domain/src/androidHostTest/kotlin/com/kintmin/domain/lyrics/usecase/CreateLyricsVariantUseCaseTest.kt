package com.kintmin.domain.lyrics.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateLyricsVariantUseCaseTest {

    private val audioMediaRepository = mockk<AudioMediaRepository>()
    private val translationRepository = mockk<LyricsTranslationRepository>()
    private val useCase = CreateLyricsVariantUseCase(
        audioMediaRepository = audioMediaRepository,
        lyricsTranslationRepository = translationRepository,
        getLyricsSongLanguage = GetLyricsSongLanguageUseCase(translationRepository),
        parseLyricsUseCase = ParseLyricsUseCase(),
        serializeLyricsUseCase = SerializeLyricsUseCase(),
        appLog = mockk(relaxed = true),
    )

    init {
        coEvery { translationRepository.detectLanguage(any()) } returns Result.success("en")
    }

    @Test
    fun `싱크 가사를 번역하면 원본 타임스탬프를 유지한 LRC로 저장한다`() = runTest {
        val path = "/lyrics/abc.lrc"
        coEvery { audioMediaRepository.getLyrics(path) } returns
            Result.success("[00:01.00]hello\n[00:03.00]world")
        // 번역 엔진은 줄 구조를 보존해 반환한다고 가정한다.
        coEvery { translationRepository.translate(any(), any()) } returns
            Result.success("안녕\n세계")
        val savedText = slot<String>()
        coEvery {
            audioMediaRepository.saveVariantLyrics(path, LyricsVariant.TRANSLATION, capture(savedText))
        } returns Result.success(Unit)

        val result = useCase(audioMediaId = 1, lyricFileFullPath = path, variant = LyricsVariant.TRANSLATION, isUserEdit = false)

        assertTrue(result.isSuccess)
        assertEquals("[00:01.00]안녕\n[00:03.00]세계", savedText.captured)
        // 엔진에는 타임태그를 뗀 텍스트만 넘긴다.
        coVerify(exactly = 1) { translationRepository.translate("hello\nworld", any()) }
    }

    @Test
    fun `번역은 영어가 섞여 있어도 곡의 언어에서 한다`() = runTest {
        val path = "/lyrics/abc.lrc"
        coEvery { audioMediaRepository.getLyrics(path) } returns Result.success("[00:01.00]君の名前\n[00:03.00]baby baby")
        coEvery { translationRepository.translate(any(), "ja") } returns Result.success("your name\nbaby baby")
        coEvery { audioMediaRepository.saveVariantLyrics(any(), any(), any()) } returns Result.success(Unit)

        val result = useCase(audioMediaId = 1, lyricFileFullPath = path, variant = LyricsVariant.TRANSLATION, isUserEdit = false)

        assertTrue(result.isSuccess)
    }

    @Test
    fun `원문과 같은 줄은 타임태그만 남기고 비운다`() = runTest {
        val path = "/lyrics/abc.lrc"
        coEvery { audioMediaRepository.getLyrics(path) } returns Result.success("[00:01.00]사랑해\n[00:03.00]baby")
        coEvery { translationRepository.translate(any(), any()) } returns Result.success("I love you\nbaby")
        val savedText = slot<String>()
        coEvery { audioMediaRepository.saveVariantLyrics(any(), any(), capture(savedText)) } returns Result.success(Unit)

        useCase(audioMediaId = 1, lyricFileFullPath = path, variant = LyricsVariant.TRANSLATION, isUserEdit = false)

        assertEquals("[00:01.00]I love you\n[00:03.00]", savedText.captured)
    }

    @Test
    fun `한 줄도 바뀌지 않으면 저장하지 않고 실패한다`() = runTest {
        val path = "/lyrics/abc.lrc"
        coEvery { audioMediaRepository.getLyrics(path) } returns Result.success("[00:01.00]hello\n[00:03.00]world")
        coEvery { translationRepository.translate(any(), any()) } returns Result.success("hello\nworld")
        coEvery { audioMediaRepository.saveVariantLyrics(any(), any(), any()) } returns Result.success(Unit)

        val result = useCase(audioMediaId = 1, lyricFileFullPath = path, variant = LyricsVariant.TRANSLATION, isUserEdit = false)

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { audioMediaRepository.saveVariantLyrics(any(), any(), any()) }
    }

    @Test
    fun `음차 변환은 transliterate 엔진을 호출한다`() = runTest {
        val path = "/lyrics/xyz.lrc"
        coEvery { audioMediaRepository.getLyrics(path) } returns Result.success("[00:00.50]君")
        coEvery { translationRepository.transliterate(any()) } returns Result.success("키미")
        coEvery {
            audioMediaRepository.saveVariantLyrics(path, LyricsVariant.TRANSLITERATION, any())
        } returns Result.success(Unit)

        val result = useCase(audioMediaId = 1, lyricFileFullPath = path, variant = LyricsVariant.TRANSLITERATION, isUserEdit = false)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { translationRepository.transliterate("君") }
    }

    @Test
    fun `가사 내용이 비어 있으면 실패한다`() = runTest {
        val path = "/lyrics/empty.lrc"
        coEvery { audioMediaRepository.getLyrics(path) } returns Result.success("")

        val result = useCase(audioMediaId = 1, lyricFileFullPath = path, variant = LyricsVariant.TRANSLATION, isUserEdit = false)

        assertTrue(result.isFailure)
    }

    @Test
    fun `사용자가 만든 번역은 가사를 고친 것으로 남긴다`() = runTest {
        val path = "/lyrics/abc.lrc"
        coEvery { audioMediaRepository.getLyrics(path) } returns Result.success("hello")
        coEvery { translationRepository.translate(any(), any()) } returns Result.success("안녕")
        coEvery { audioMediaRepository.saveVariantLyrics(any(), any(), any()) } returns Result.success(Unit)
        coEvery { audioMediaRepository.markLyricsEdited(7) } returns Result.success(Unit)

        useCase(audioMediaId = 7, lyricFileFullPath = path, variant = LyricsVariant.TRANSLATION, isUserEdit = true)

        coVerify(exactly = 1) { audioMediaRepository.markLyricsEdited(7) }
    }

    @Test
    fun `받을 때 자동으로 만든 번역은 고친 것으로 남기지 않는다`() = runTest {
        val path = "/lyrics/abc.lrc"
        coEvery { audioMediaRepository.getLyrics(path) } returns Result.success("hello")
        coEvery { translationRepository.translate(any(), any()) } returns Result.success("안녕")
        coEvery { audioMediaRepository.saveVariantLyrics(any(), any(), any()) } returns Result.success(Unit)

        useCase(audioMediaId = 7, lyricFileFullPath = path, variant = LyricsVariant.TRANSLATION, isUserEdit = false)

        coVerify(exactly = 0) { audioMediaRepository.markLyricsEdited(any()) }
    }
}
