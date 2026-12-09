package com.kintmin.data.karaoke_pitch

import kotlinx.serialization.Serializable

@Serializable
internal data class SavedPitchNotes(
    val version: Int,
    /** 분석한 음원의 파일 이름. 곡의 음원이 바뀌면 이 결과를 쓰지 않는다. */
    val sourceFileName: String,
    /** `[startMs, endMs, midi]` */
    val notes: List<List<Long>>,
)
