package com.kintmin.data.engine.translation

/**
 * 시스템과 감지기가 주는 BCP-47 태그를 번역 엔진의 언어 코드로 맞춘다. 지역은 떼고, 중국어는 간체와 번체로 가른다.
 * 감지기가 `zh-Latn` 처럼 로마자로 적힌 다른 언어라고 한 것은 그 언어로 번역할 수 없어 그대로 둔다.
 */
internal fun normalizeLanguage(tag: String): String {
    if (tag.endsWith("-Latn")) return tag
    val parts = tag.split('-')
    return when (val language = parts.first()) {
        "zh" -> if ("Hant" in parts || ("Hans" !in parts && parts.any { it in TRADITIONAL_REGIONS })) "zh-Hant" else "zh-Hans"
        "no" -> "nb"
        "fil" -> "tl"
        else -> language
    }
}

private val TRADITIONAL_REGIONS = setOf("TW", "HK", "MO")
