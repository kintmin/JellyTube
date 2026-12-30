package com.kintmin.presentation.extension

import com.kintmin.domain.melody_studio.model.MelodyInstrument

val MelodyInstrument.label: String
    get() = when (this) {
        MelodyInstrument.PIANO -> "피아노"
        MelodyInstrument.LEAD -> "8비트 멜로디"
        MelodyInstrument.SOFT_LEAD -> "8비트 부드러운 멜로디"
        MelodyInstrument.PURE_LEAD -> "8비트 맑은 멜로디"
        MelodyInstrument.ARPEGGIO -> "8비트 아르페지오"
        MelodyInstrument.BASS -> "8비트 베이스"
        MelodyInstrument.BASS_GUITAR -> "베이스 기타"
        MelodyInstrument.DRUMS -> "8비트 드럼"
        MelodyInstrument.ACOUSTIC_DRUMS -> "어쿠스틱 드럼"
    }
