package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyScore

/** 한 레이어의 음표를 바꾼 [score]. [indices] 는 그 레이어에서 바꾼 음표의 순번이다. */
data class VariedNotes(val score: MelodyScore, val indices: Set<Int>)
