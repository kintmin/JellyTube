package com.kintmin.domain.chord_studio.model

import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordMove

/**
 * 이은 화음의 한 자리. [move] 는 앞 화음에서 넘어온 길이다. 첫 화음이거나 이름 붙은 길이 아니면 null 이다. [halves] 는 길이로, 치는
 * 방식이 화음 하나에 쓰는 만큼을 반으로 나눠 센다. [direction] 은 소리를 앞 화음보다 높이거나 낮출 때만 있다.
 */
data class LinkedChord(
    val chord: Chord,
    val move: ChordMove?,
    val halves: Int = HALVES_IN_SLOT,
    val direction: SoundDirection? = null,
) {

    companion object {
        const val HALVES_IN_SLOT = 2
    }
}
