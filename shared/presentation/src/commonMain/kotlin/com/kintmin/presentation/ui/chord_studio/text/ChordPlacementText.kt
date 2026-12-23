package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.melody_studio.model.MelodyScore

/** 만들던 곡의 눈금에 적힌 마디 번호. */
internal val ChordPlacement.barLabel: String get() = "${startTick / MelodyScore.TICKS_PER_BAR + 1}마디"
