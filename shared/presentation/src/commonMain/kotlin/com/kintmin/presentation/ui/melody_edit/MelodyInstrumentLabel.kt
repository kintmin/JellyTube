package com.kintmin.presentation.ui.melody_edit

import com.kintmin.domain.melody_studio.model.MelodyInstrument

val MelodyInstrument.label: String
    get() = when (this) {
        MelodyInstrument.LEAD -> "멜로디"
        MelodyInstrument.SOFT_LEAD -> "부드러운 멜로디"
        MelodyInstrument.ARPEGGIO -> "아르페지오"
        MelodyInstrument.BASS -> "베이스"
        MelodyInstrument.DRUMS -> "드럼"
    }
