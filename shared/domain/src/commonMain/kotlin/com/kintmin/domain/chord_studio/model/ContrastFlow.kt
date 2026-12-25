package com.kintmin.domain.chord_studio.model

/** 펼친 곡에서 벗어날 때 지날 흐름. [progression] 은 [flow] 를 곡의 조로 옮겨 그 뒤에 이은 것이다. */
data class ContrastFlow(val flow: ThemeFlow, val progression: ChordProgression)
