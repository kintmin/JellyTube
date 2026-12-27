package com.kintmin.data.repository_impl

import com.kintmin.data.engine.translation.LyricsTranslator
import com.kintmin.data.engine.transliteration.LyricsTransliterator
import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository

internal class LyricsTranslationRepositoryImpl(
    private val lyricsTranslator: LyricsTranslator,
    private val lyricsTransliterator: LyricsTransliterator,
) : LyricsTranslationRepository {

    /** 못 하면 [translate] 가 원문을 그대로 돌려준다. */
    override fun isTranslationSupported(): Boolean = lyricsTranslator.isSupported

    override suspend fun getUserLanguage(): String = lyricsTranslator.userLanguage()

    override suspend fun detectLanguage(text: String): Result<String?> = lyricsTranslator.detectLanguage(text)

    override suspend fun translate(text: String, sourceLanguage: String?): Result<String> =
        lyricsTranslator.translate(text, sourceLanguage)

    /** 줄 구조는 보존한다. */
    override suspend fun transliterate(text: String): Result<String> =
        lyricsTransliterator.transliterate(text, toHangul = getUserLanguage() == KOREAN)
}

private const val KOREAN = "ko"
