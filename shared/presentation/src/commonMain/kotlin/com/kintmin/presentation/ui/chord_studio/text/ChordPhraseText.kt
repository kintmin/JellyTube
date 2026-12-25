package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordPhrase
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.presentation.extension.ChordText

/** 용어 자리에는 이을 화음을 적는다. 지금 곡의 [theme] 에서 벗어나는 흐름은 어떤 분위기로 가는지도 밝힌다. */
internal fun ChordPhrase.textIn(theme: SongTheme?): ChordText {
    val flow = flow
    return ChordText(
        name = flow?.text?.name ?: "처음으로 돌아가기",
        term = links.joinToString { it.chord.label },
        reason = when {
            flow == null -> "귀에 익은 처음을 되풀이합니다."
            isSecondHalf -> "지금 흐름의 뒤 절반입니다."
            flow.theme == theme -> flow.text.term
            else -> "${flow.text.term}. ${flow.theme.mood}"
        },
    )
}
