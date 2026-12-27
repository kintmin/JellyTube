package com.kintmin.domain.melody_studio.rule

/** 멜로디 만들기에서 나온 곡의 출처 문자열 규약. */
object MelodyAudioSource {
    private const val SCHEME_PREFIX = "melody://"

    fun build(uniqueId: String): String = "$SCHEME_PREFIX$uniqueId"

    fun isMelody(source: String): Boolean = source.startsWith(SCHEME_PREFIX)
}
