package com.kintmin.domain.lyrics.repository

interface LyricsTranslationRepository {
    /** 이 기기에서 뜻 번역을 할 수 있는지. 못 하면 [translate] 가 원문을 그대로 돌려준다. */
    fun isTranslationSupported(): Boolean

    /** 외국어 가사 텍스트를 한국어(의미)로 번역한다. 원문 언어는 줄마다 감지하고, 줄 구조는 보존한다. */
    suspend fun translate(text: String): Result<String>

    /** 외국어 가사 텍스트를 한글 음차(발음)로 변환한다. 줄 구조는 보존한다. */
    suspend fun transliterate(text: String): Result<String>
}
