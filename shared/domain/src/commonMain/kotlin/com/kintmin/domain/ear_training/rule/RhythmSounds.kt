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

private const val CLOSED_HAT = 42
private const val TICKS_PER_BAR = BEATS * MelodyNote.TICKS_PER_BEAT

private const val COUNT_IN_VELOCITY = 100

/** 박을 알리는 하이햇이 맞힐 소리를 가리지 않을 만큼 작다. */
private const val BEAT_VELOCITY = 50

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

/** 하이햇은 [bars] 내내 박마다 울린다. */
private fun RhythmQuestion.soundOfBars(bars: List<Set<RhythmHit>>): EarTestSound {
    val cellTick = MelodyNote.TICKS_PER_BEAT / cellsPerBeat
    fun hitNote(startTick: Int, midi: Int, velocity: Int) = MelodyNote(startTick, cellTick, midi, velocity)
    val score = MelodyScore(
        // 16분음표는 같은 빠르기면 두 배로 촘촘해 하나하나 가려 듣기 어렵다.
        bpm = if (cellsPerBeat > 2) 75 else 100,
        layers = listOf(
            MelodyNoteLayer(
                MelodyInstrument.DRUMS,
                bars.flatMapIndexed { bar, hits -> hits.map { hitNote(bar * TICKS_PER_BAR + it.cell * cellTick, it.drum.midi, it.drum.velocity) } },
            ),
            MelodyNoteLayer(
                MelodyInstrument.DRUMS,
                List(bars.size * BEATS) { beat ->
                    val isCountIn = bars[beat / BEATS].isEmpty()
                    hitNote(beat * MelodyNote.TICKS_PER_BEAT, CLOSED_HAT, if (isCountIn) COUNT_IN_VELOCITY else BEAT_VELOCITY)
                },
            ),
        ),
    )
    return EarTestSound(score, leadInMs = score.msOf(TICKS_PER_BAR))
}
