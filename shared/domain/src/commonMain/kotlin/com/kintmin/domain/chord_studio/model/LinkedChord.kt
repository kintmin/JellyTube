package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordMove

/** 이은 화음의 한 자리. [move] 는 앞 화음에서 넘어온 길이다. 첫 화음이거나 이름 붙은 길이 아니면 null 이다. */
data class LinkedChord(val chord: Chord, val move: ChordMove?)
