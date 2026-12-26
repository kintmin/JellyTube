package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote

private const val BEATS_PER_BAR = 4
private const val BEAT_LENGTH_TICK = MelodyNote.TICKS_PER_BEAT / 8
internal const val CLOSED_HAT = 42

/** 음 사이를 비워야 같은 높이의 음이 이어져도 둘로 들린다. */
internal const val MELODY_GAP_TICK = MelodyNote.TICKS_PER_BEAT / 16

/** 더 크면 박을 알리는 하이햇이 묻힌다. */
internal const val MELODY_OVER_HI_HAT_VOLUME = 0.35f

/** 박을 알리는 소리. 마디의 첫 박만 [barStartMidi] 와 [accent] 로 도드라진다. */
internal class Metronome(
    val instrument: MelodyInstrument,
    val volume: Float,
    private val barStartMidi: Int,
    private val beatMidi: Int,
    private val accent: Int,
    private val countInVelocity: Int,
    private val beatVelocity: Int,
) {
    fun notesOf(bar: Int, isCountIn: Boolean): List<MelodyNote> = List(BEATS_PER_BAR) { beat ->
        val isBarStart = beat == 0
        MelodyNote(
            startTick = (bar * BEATS_PER_BAR + beat) * MelodyNote.TICKS_PER_BEAT,
            lengthTick = BEAT_LENGTH_TICK,
            midi = if (isBarStart) barStartMidi else beatMidi,
            velocity = (if (isCountIn) countInVelocity else beatVelocity) + if (isBarStart) accent else 0,
        )
    }
}

internal val HI_HAT_METRONOME = Metronome(
    instrument = MelodyInstrument.DRUMS,
    volume = 1f,
    barStartMidi = CLOSED_HAT,
    beatMidi = CLOSED_HAT,
    accent = 27,
    countInVelocity = 100,
    beatVelocity = 70,
)

internal val TONE_METRONOME = Metronome(
    instrument = MelodyInstrument.SOFT_LEAD,
    volume = 0.35f,
    barStartMidi = 84,
    beatMidi = 77,
    accent = 0,
    countInVelocity = 60,
    beatVelocity = 24,
)
