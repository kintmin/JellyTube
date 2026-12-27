package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.melody_studio.model.MelodyNote

/**
 * 붙인 뒤에 손으로 고친 음표. 시각은 부분의 시작부터 잰다. [bass], [tones], [dynamics] 는 고칠 때 거기서 치던 것이라, 화음과 세기가
 * 그때와 같아지면 이 음표로 돌아간다.
 */
data class EditedNotes(
    val startTick: Int,
    val endTick: Int,
    val bass: Int,
    val tones: Set<Int>,
    val dynamics: ChordDynamics,
    val notes: List<MelodyNote>,
) {
    val ticks: IntRange get() = startTick until endTick
}
