package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.RhythmDrum
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.ear_training.model.RhythmQuestion.Companion.BEATS
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore

private const val TICKS_PER_BAR = BEATS * MelodyNote.TICKS_PER_BEAT

/** 박을 알리는 소리. 드럼으로 내면 맞힐 리듬의 일부로 들린다. 마디의 첫 박만 높다. */
private val BEAT_INSTRUMENT = MelodyInstrument.SOFT_LEAD
private const val BAR_START_MIDI = 84
private const val BEAT_MIDI = 77
private const val BEAT_LENGTH_TICK = MelodyNote.TICKS_PER_BEAT / 8
private const val COUNT_IN_VELOCITY = 60
private const val BEAT_VELOCITY = 24

/** 리듬이 나오는 동안에는 가장 약한 킥보다도 작게 들린다. */
private const val BEAT_VOLUME = 0.35f

/** 폰 스피커는 낮은 소리를 거의 내지 못해, 같은 세기로 치면 킥이 스네어에 묻힌다. */
private val RhythmDrum.velocity: Int
    get() = when (this) {
        RhythmDrum.SNARE -> 50
        RhythmDrum.KICK -> 127
    }

/** 예비 박 한 마디 뒤에 문제를 들려준다. */
val RhythmQuestion.sound: EarTestSound get() = soundOfBars(listOf(emptySet(), answer))

/** 고른 답 [chosen] 과 정답을 이어 들려준다. 마디마다 예비 박이 앞선다. */
fun RhythmQuestion.soundOfComparison(chosen: Set<RhythmHit>): EarTestSound =
    soundOfBars(listOf(emptySet(), chosen, emptySet(), answer))

/** 박을 알리는 소리는 [bars] 내내 이어진다. */
private fun RhythmQuestion.soundOfBars(bars: List<Set<RhythmHit>>): EarTestSound {
    val cellTick = MelodyNote.TICKS_PER_BEAT / cellsPerBeat
    val score = MelodyScore(
        // 16분음표는 같은 빠르기면 두 배로 촘촘해 하나하나 가려 듣기 어렵다.
        bpm = if (cellsPerBeat > 2) 75 else 100,
        layers = listOf(
            MelodyNoteLayer(
                MelodyInstrument.DRUMS,
                bars.flatMapIndexed { bar, hits ->
                    hits.map { MelodyNote(bar * TICKS_PER_BAR + it.cell * cellTick, cellTick, it.drum.midi, it.drum.velocity) }
                },
            ),
            MelodyNoteLayer(
                BEAT_INSTRUMENT,
                List(bars.size * BEATS) { beat ->
                    val isCountIn = bars[beat / BEATS].isEmpty()
                    MelodyNote(
                        startTick = beat * MelodyNote.TICKS_PER_BEAT,
                        lengthTick = BEAT_LENGTH_TICK,
                        midi = if (beat % BEATS == 0) BAR_START_MIDI else BEAT_MIDI,
                        velocity = if (isCountIn) COUNT_IN_VELOCITY else BEAT_VELOCITY,
                    )
                },
                volume = BEAT_VOLUME,
            ),
        ),
    )
    return EarTestSound(score, leadInMs = score.msOf(TICKS_PER_BAR), countInBars = bars.indices.filter { bars[it].isEmpty() })
}
