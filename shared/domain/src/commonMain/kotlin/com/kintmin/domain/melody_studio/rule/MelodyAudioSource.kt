package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.audio_edit.model.EditedAudioSource

/** 멜로디 만들기에서 나온 곡의 출처 문자열 규약. */
object MelodyAudioSource {
    private const val SCHEME_PREFIX = "melody://"

    fun build(uniqueId: String): String = "$SCHEME_PREFIX$uniqueId"

    fun isMelody(source: String): Boolean = source.startsWith(SCHEME_PREFIX)

    /** 멜로디 만들기에서 나왔거나, 그 곡의 편집본을 새 곡으로 저장한 것. */
    fun isMelodyOrEdited(source: String): Boolean = isMelody(EditedAudioSource.originSourceOf(source))
}
