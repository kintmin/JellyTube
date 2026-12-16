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

    override suspend fun translate(text: String): Result<String> =
        lyricsTranslator.translateToKorean(text)

    /** 줄 구조는 보존한다. */
    override suspend fun transliterate(text: String): Result<String> =
        lyricsTransliterator.transliterateToKorean(text)
}
