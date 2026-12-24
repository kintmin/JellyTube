package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.rule.fits

/** 만들던 곡의 눈금에 적힌 마디 번호. */
internal val ChordPlacement.barLabel: String get() = "${startTick / score.ticksPerBar + 1}마디"

/** [pattern] 으로 치면 화음이 만들던 곡의 마디 선과 어긋날 때만 있는 말. */
internal fun ChordPlacement.offBarMarkOf(pattern: ChordPattern): String? = "마디와 어긋남".takeUnless { fits(pattern) }

internal fun ChordPlacement.offBarReasonOf(pattern: ChordPattern): String? {
    if (fits(pattern)) return null
    val ownMeter = pattern.beatsPerBar?.let { "${it}박이라 " }.orEmpty()
    return "${ownMeter}이 곡의 ${score.beatsPerBar}박 마디와 어긋납니다."
}
