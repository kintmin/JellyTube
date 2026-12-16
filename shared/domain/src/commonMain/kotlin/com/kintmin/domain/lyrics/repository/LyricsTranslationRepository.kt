package com.kintmin.domain.lyrics.repository

interface LyricsTranslationRepository {
    fun isTranslationSupported(): Boolean

    suspend fun translate(text: String): Result<String>

    suspend fun transliterate(text: String): Result<String>
}
