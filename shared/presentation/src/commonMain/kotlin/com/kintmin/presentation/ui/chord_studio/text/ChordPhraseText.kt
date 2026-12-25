package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordPhrase
import com.kintmin.domain.chord_studio.model.PhraseGoal
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.presentation.extension.ChordText

/** 용어 자리에는 이을 화음을 적는다. 지금 곡의 [theme] 에서 벗어나는 흐름은 어떤 분위기로 가는지도 밝힌다. */
internal fun ChordPhrase.textIn(theme: SongTheme?): ChordText = ChordText(
    name = flow?.text?.name ?: if (goal == PhraseGoal.TWO_FIVE_ONE) "2-5-1로 맺기" else "처음으로 돌아가기",
    term = links.joinToString { it.chord.label },
    reason = when (goal) {
        PhraseGoal.SECOND_HALF -> "지금 흐름의 뒤 절반입니다."
        PhraseGoal.OPENING -> "귀에 익은 처음을 되풀이합니다."
        PhraseGoal.TWO_FIVE_ONE -> "마지막 화음을 2도로 보고, 5도를 거쳐 으뜸화음에서 맺습니다. 재즈에서 가장 흔한 길입니다."
        PhraseGoal.NEW_FLOW -> flow?.reasonIn(theme).orEmpty()
    },
)

private fun ThemeFlow.reasonIn(theme: SongTheme?): String =
    if (this.theme == theme) text.term else "${text.term}. ${this.theme.mood}"
