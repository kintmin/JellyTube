package com.kintmin.presentation.port.playback

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyScore

/** 만드는 중인 멜로디를 들려준다. 메인 재생과 별개다. */
interface MelodyPlayer {

    /** [previewNote] 가 내는 소리는 재생으로 치지 않는다. */
    val isPlaying: Boolean

    val currentPositionMs: Long?

    fun play(score: MelodyScore, startAtMs: Long)

    /** 재생을 끊지 않고 고친 음표를 반영한다. 빠르기가 다른 악보는 [play] 로 다시 시작해야 한다. */
    fun setScore(score: MelodyScore)

    fun pause()

    /** 음 하나만 짧게 낸다. 재생 중이면 재생을 끊는다. */
    fun previewNote(instrument: MelodyInstrument, midi: Int)

    fun release()
}
