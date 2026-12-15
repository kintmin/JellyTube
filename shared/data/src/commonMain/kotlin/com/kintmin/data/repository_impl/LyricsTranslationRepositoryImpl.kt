package com.kintmin.data.repository_impl

import com.kintmin.data.engine.translation.LyricsTranslator
import com.kintmin.data.engine.transliteration.LyricsTransliterator
import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository

internal class LyricsTranslationRepositoryImpl(
    private val lyricsTranslator: LyricsTranslator,
    private val lyricsTransliterator: LyricsTransliterator,
) : LyricsTranslationRepository {

    override fun isTranslationSupported(): Boolean = lyricsTranslator.isSupported

    override suspend fun translate(text: String): Result<String> =
        lyricsTranslator.translateToKorean(text)

    override suspend fun transliterate(text: String): Result<String> =
        lyricsTransliterator.transliterateToKorean(text)
}
