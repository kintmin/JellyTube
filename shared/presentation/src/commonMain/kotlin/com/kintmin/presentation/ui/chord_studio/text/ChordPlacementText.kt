package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.rule.fits

/** 만들던 곡의 눈금에 적힌 마디 번호. */
internal val ChordPlacement.barLabel: String get() = barLabelAt(0)

/** 얹은 멜로디의 [bar] 번째 마디. 만들던 곡이 없으면 첫 마디부터 센다. */
internal fun ChordPlacement?.barLabelAt(bar: Int): String = "${(this?.run { startTick / score.ticksPerBar } ?: 0) + bar + 1}마디"

/** 고르는 자리에서 누르면 들리는 것. 곡에서 알아들은 앞 화음은 이은 화음처럼 늘어놓지 않으므로 여기서 밝힌다. */
internal val ChordPlacement?.listeningText: String
    get() = this?.preceding?.lastOrNull()?.let { "누르면 앞 마디의 화음(${it.label})부터 이어서 들려줍니다." } ?: "누르면 들려줍니다."

/** 붙인 뒤에 반주를 손으로 고쳤을 때만 있는 말. */
internal val ChordPlacement.editedMark: String?
    get() = "보이싱이나 치는 방식을 바꾸면 손으로 고친 반주는 남지 않습니다. 베이스를 바꾸면 고친 베이스만 새로 칩니다."
        .takeIf { edits.any { (role, edits) -> role != ChordRole.TUNE && edits.isNotEmpty() } }

/** [pattern] 으로 치면 화음이 만들던 곡의 마디 선과 어긋날 때만 있는 말. */
internal fun ChordPlacement.offBarMarkOf(pattern: ChordPattern): String? = "마디와 어긋남".takeUnless { fits(pattern) }

internal fun ChordPlacement.offBarReasonOf(pattern: ChordPattern): String? {
    if (fits(pattern)) return null
    val ownMeter = pattern.beatsPerBar?.let { "${it}박이라 " }.orEmpty()
    return "${ownMeter}이 곡의 ${score.beatsPerBar}박 마디와 어긋납니다."
}
