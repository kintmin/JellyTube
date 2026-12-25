package com.kintmin.domain.chord_studio.model

/**
 * 한꺼번에 이을 화음. [flow] 는 따라가는 테마의 흐름이고, null 이면 곡의 처음으로 돌아가는 것이다. 흐름의 앞 절반을 이미 지나왔으면
 * [isSecondHalf] 다.
 */
data class ChordPhrase(val links: List<LinkedChord>, val flow: ThemeFlow?, val isSecondHalf: Boolean = false)
