package com.kintmin.data.engine.translation

/** 언어는 [normalizeLanguage] 를 거친 코드다. */
internal interface LyricsTranslationEngine {

    /** false 면 이 기기에서 번역하지 못해 [translate] 가 원문을 그대로 돌려준다. */
    val isSupported: Boolean

    suspend fun supportsTarget(language: String): Boolean

    /** 요청마다 BCP-47 언어 태그. 감지하지 못하면 null 이다. 순서와 개수는 요청과 같다. */
    suspend fun detectLanguages(texts: List<String>): List<String?>

    /** 결과는 요청과 같은 순서·같은 개수다. [source] 를 번역하지 못하는 엔진이면 원문을 그대로 돌려준다. */
    suspend fun translate(lines: List<String>, source: String, target: String): List<String>
}
