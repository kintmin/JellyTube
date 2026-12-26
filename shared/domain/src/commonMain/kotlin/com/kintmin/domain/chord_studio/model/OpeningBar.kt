package com.kintmin.domain.chord_studio.model

/** 곡의 처음에 부른 한 마디. 제 악절의 [place] 번째 마디로, 음의 종류가 [tones] 인 화음 위에서 건반 [key] 를 디뎠다. */
data class OpeningBar(val place: Int, val key: Int, val tones: Set<Int>)
