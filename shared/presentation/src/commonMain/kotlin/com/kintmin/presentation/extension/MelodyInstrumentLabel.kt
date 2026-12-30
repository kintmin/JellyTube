package com.kintmin.presentation.extension

import com.kintmin.domain.melody_studio.model.MelodyInstrument

val MelodyInstrument.label: String
    get() = when (this) {
        MelodyInstrument.PIANO -> "피아노"
        MelodyInstrument.LEAD -> "멜로디"
        MelodyInstrument.SOFT_LEAD -> "부드러운 멜로디"
        MelodyInstrument.PURE_LEAD -> "맑은 멜로디"
        MelodyInstrument.ARPEGGIO -> "아르페지오"
        MelodyInstrument.BASS -> "베이스"
        MelodyInstrument.DRUMS -> "드럼"
    }
