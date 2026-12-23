package com.kintmin.domain.lyrics.usecase

import com.kintmin.domain.lyrics.model.LyricsLine
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetAvailableLyricsVariantsUseCaseTest {

    private suspend fun variants(
        user: String,
        vararg lines: String,
        detected: Result<String?> = Result.success("en"),
    ): Set<LyricsVariant> {
        val repository = mockk<LyricsTranslationRepository> {
            coEvery { getUserLanguage() } returns user
            coEvery { detectLanguage(any()) } returns detected
        }
        return GetAvailableLyricsVariantsUseCase(repository, GetLyricsSongLanguageUseCase(repository))(lines.map { LyricsLine(timeMs = null, text = it) })
    }

    @Test
    fun `영어가 섞인 한국어 곡은 한국어 사용자에게만 아무것도 만들지 않는다`() = runTest {
        val song = arrayOf("I love you baby", "all night long", "사랑해")

        assertEquals(NONE, variants("ko", *song))
        assertEquals(BOTH, variants("en", *song))
        assertEquals(BOTH, variants("ja", *song))
    }

    @Test
    fun `일본어 곡은 일본어 사용자에게만 아무것도 만들지 않는다`() = runTest {
        val song = arrayOf("I love you", "愛してる")

        assertEquals(NONE, variants("ja", *song))
        assertEquals(BOTH, variants("ko", *song))
        assertEquals(BOTH, variants("en", *song))
    }

    @Test
    fun `한글과 가나가 함께 있으면 한국어 곡이다`() = runTest {
        assertEquals(NONE, variants("ko", "사랑해", "愛してる"))
        assertEquals(BOTH, variants("ja", "사랑해", "愛してる"))
    }

    @Test
    fun `글자로 알 수 없는 곡은 감지한 언어가 다르면 번역만 만든다`() = runTest {
        assertEquals(NONE, variants("en", "I love you"))
        assertEquals(TRANSLATION_ONLY, variants("ko", "I love you"))
    }

    @Test
    fun `언어를 모르거나 감지에 실패하면 번역을 만들 수 있게 둔다`() = runTest {
        assertEquals(TRANSLATION_ONLY, variants("en", "la la la", detected = Result.success(null)))
        assertEquals(TRANSLATION_ONLY, variants("en", "la la la", detected = Result.failure(IllegalStateException())))
    }

    @Test
    fun `중국어 간체와 번체는 같은 언어다`() = runTest {
        assertEquals(NONE, variants("zh-Hant", "我爱你", detected = Result.success("zh-Hans")))
    }

    @Test
    fun `내용이 없는 가사에는 아무것도 만들지 않는다`() = runTest {
        assertEquals(NONE, variants("ko", "", " "))
    }

    private companion object {
        val NONE = emptySet<LyricsVariant>()
        val TRANSLATION_ONLY = setOf(LyricsVariant.TRANSLATION)
        val BOTH = setOf(LyricsVariant.TRANSLATION, LyricsVariant.TRANSLITERATION)
    }
}
