package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Tonality

/**
 * 한꺼번에 이을 화음. [flow] 는 테마의 흐름을 따라갈 때만 있다. [tonality] 는 조를 모르던 곡이 이것을 이으면서 갖게 되는 조다.
 */
data class ChordPhrase(
    val links: List<LinkedChord>,
    val goal: PhraseGoal,
    val flow: ThemeFlow? = null,
    val tonality: Tonality? = null,
)
