package com.kintmin.domain.lyrics.model

/**
 * 원본 가사에서 파생되는 변형 가사 종류.
 * - TRANSLATION: 사용자의 언어로 옮긴 의미 번역
 * - TRANSLITERATION: 읽는 법. 한국어 사용자에게는 한글, 그 외에는 로마자
 */
enum class LyricsVariant {
    TRANSLATION,
    TRANSLITERATION,
}
