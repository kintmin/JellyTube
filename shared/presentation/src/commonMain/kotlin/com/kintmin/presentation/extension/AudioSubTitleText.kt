package com.kintmin.presentation.extension

import kotlin.time.Duration

/** 곡 행의 둘째 줄. "아티스트 | 3:00 | 설명" 에서 빈 항목은 구분자와 함께 빠진다. */
internal fun audioSubTitleText(artist: String, audioDuration: Duration?, description: String = ""): String =
    listOf(artist, audioDuration?.to_hh_colon_mm_colon_ss() ?: "알 수 없음", description)
        .filter { it.isNotBlank() }
        .joinToString(" | ")
