package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.presentation.port.playback.MelodyPlayer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler

/** [scheduler] 의 가상 시간으로 울리는 플레이어. 다 울리면 저절로 멈춘다. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class VirtualMelodyPlayer(private val scheduler: TestCoroutineScheduler) : MelodyPlayer {

    private var started: MelodyScore? = null
    private var startedAt = 0L

    /** 지금 울리는 것. */
    val playing: MelodyScore? get() = started?.takeIf { currentPositionMs < it.endMs }

    override val isPlaying: Boolean get() = playing != null

    override val currentPositionMs: Long get() = scheduler.currentTime - startedAt

    override fun play(score: MelodyScore, startAtMs: Long, pcmOf: (MelodyMaterial) -> MelodyPcm?) {
        started = score
        startedAt = scheduler.currentTime - startAtMs
    }

    override fun pause() {
        started = null
    }

    override fun setScore(score: MelodyScore) = Unit
    override fun holdNote(instrument: MelodyInstrument, pitch: Double) = Unit
    override fun moveHeldNote(pitch: Double) = Unit
    override fun releaseNote() = Unit
    override fun release() = Unit
}
