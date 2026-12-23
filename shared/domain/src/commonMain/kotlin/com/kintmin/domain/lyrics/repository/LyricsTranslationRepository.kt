package com.kintmin.domain.lyrics.repository

interface LyricsTranslationRepository {
    fun isTranslationSupported(): Boolean

    suspend fun getUserLanguage(): String

    suspend fun detectLanguage(text: String): Result<String?>

    /** [sourceLanguage] 가 null 이면 줄마다 언어를 감지한다. */
    suspend fun translate(text: String, sourceLanguage: String?): Result<String>

    suspend fun transliterate(text: String): Result<String>
}
