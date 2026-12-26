package com.kintmin.presentation.port.playback

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.port.MelodyPcm

/** 만드는 중인 멜로디를 들려준다. 메인 재생과 별개다. */
interface MelodyPlayer {

    /** [holdNote] 가 내는 소리는 재생으로 치지 않는다. */
    val isPlaying: Boolean

    val currentPositionMs: Long?

    /** [pcmOf] 는 소리 스레드에서 계속 부른다. 재생하는 사이 열리거나 닫힌 음원이 바로 반영된다. */
    fun play(score: MelodyScore, startAtMs: Long, pcmOf: (MelodyMaterial) -> MelodyPcm?)

    /** 재생을 끊지 않고 고친 음표를 반영한다. 빠르기가 다른 악보는 [play] 로 다시 시작해야 한다. */
    fun setScore(score: MelodyScore)

    fun pause()

    /** 음 하나를 [releaseNote] 를 부를 때까지 낸다. 재생 중이면 재생을 끊는다. [pitch] 는 건반 번호고, 건반 사이의 음은 소수다. */
    fun holdNote(instrument: MelodyInstrument, pitch: Double)

    /** 내고 있는 음을 끊지 않고 [pitch] 로 옮긴다. 내고 있지 않으면 아무 일도 없다. */
    fun moveHeldNote(pitch: Double)

    /** 바로 불러도 짧게는 들린다. */
    fun releaseNote()

    fun release()
}
