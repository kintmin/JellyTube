package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmLine
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.ear_training.model.RhythmQuestion.Companion.BEATS
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore

private const val TICKS_PER_BAR = BEATS * MelodyNote.TICKS_PER_BEAT

/** 박을 알리는 소리. 마디의 첫 박만 [barStartMidi] 와 [accent] 로 도드라진다. */
private class Metronome(
    val instrument: MelodyInstrument,
    val barStartMidi: Int,
    val beatMidi: Int,
    val volume: Float,
    val accent: Int,
    val countInVelocity: Int,
    val beatVelocity: Int,
)

/** 맞힐 소리와 같은 갈래의 소리로 박을 알리면 맞힐 리듬의 일부로 들린다. */
private val RhythmTest.metronome: Metronome
    get() = when (this) {
        RhythmTest.DRUMS -> Metronome(
            instrument = MelodyInstrument.SOFT_LEAD,
            barStartMidi = 84,
            beatMidi = 77,
            volume = 0.35f,
            accent = 0,
            countInVelocity = 60,
            beatVelocity = 24,
        )

        RhythmTest.MELODY -> Metronome(
            instrument = MelodyInstrument.DRUMS,
            barStartMidi = CLOSED_HAT,
            beatMidi = CLOSED_HAT,
            volume = 1f,
            accent = 27,
            countInVelocity = 100,
            beatVelocity = 70,
        )
    }

private const val CLOSED_HAT = 42
private const val BEAT_LENGTH_TICK = MelodyNote.TICKS_PER_BEAT / 8

/** 음 사이를 비워야 같은 높이의 음이 이어져도 둘로 들린다. */
private const val MELODY_GAP_TICK = MelodyNote.TICKS_PER_BEAT / 16

/** 더 크면 박을 알리는 하이햇이 묻힌다. */
private const val MELODY_VOLUME = 0.35f

/** 폰 스피커는 낮은 소리를 거의 내지 못해, 같은 세기로 치면 킥이 스네어에 묻힌다. */
private val RhythmLine.drumVelocity: Int get() = if (this == RhythmLine.KICK) 127 else 50

/** 예비 박 한 마디 뒤에 문제를 들려준다. */
val RhythmQuestion.sound: EarTestSound get() = soundOfBars(listOf(emptySet(), answer))

/** 고른 답 [chosen] 과 정답을 이어 들려준다. 마디마다 예비 박이 앞선다. */
fun RhythmQuestion.soundOfComparison(chosen: Set<RhythmHit>): EarTestSound =
    soundOfBars(listOf(emptySet(), chosen, emptySet(), answer))

/** 박을 알리는 소리는 [bars] 내내 이어진다. */
private fun RhythmQuestion.soundOfBars(bars: List<Set<RhythmHit>>): EarTestSound {
    val metronome = test.metronome
    val score = MelodyScore(
        // 16분음표는 같은 빠르기면 두 배로 촘촘해 하나하나 가려 듣기 어렵다.
        bpm = if (cellsPerBeat > 2) 75 else 100,
        layers = listOf(
            when (test) {
                RhythmTest.DRUMS -> MelodyNoteLayer(MelodyInstrument.DRUMS, bars.flatMapIndexed(::drumNotesOf))
                // 떨림이 있는 소리는 음의 높이를 흔든다.
                RhythmTest.MELODY -> MelodyNoteLayer(
                    MelodyInstrument.SOFT_LEAD,
                    bars.flatMapIndexed(::melodyNotesOf),
                    volume = MELODY_VOLUME,
                )
            },
            MelodyNoteLayer(
                metronome.instrument,
                List(bars.size * BEATS) { beat ->
                    val isBarStart = beat % BEATS == 0
                    val velocity = if (bars[beat / BEATS].isEmpty()) metronome.countInVelocity else metronome.beatVelocity
                    MelodyNote(
                        startTick = beat * MelodyNote.TICKS_PER_BEAT,
                        lengthTick = BEAT_LENGTH_TICK,
                        midi = if (isBarStart) metronome.barStartMidi else metronome.beatMidi,
                        velocity = velocity + if (isBarStart) metronome.accent else 0,
                    )
                },
                volume = metronome.volume,
            ),
        ),
    )
    return EarTestSound(score, leadInMs = score.msOf(TICKS_PER_BAR), countInBars = bars.indices.filter { bars[it].isEmpty() })
}

private val RhythmQuestion.cellTick: Int get() = MelodyNote.TICKS_PER_BEAT / cellsPerBeat

private fun RhythmQuestion.drumNotesOf(bar: Int, hits: Set<RhythmHit>): List<MelodyNote> = hits.mapNotNull { hit ->
    hit.line.drumMidi?.let { MelodyNote(bar * TICKS_PER_BAR + hit.cell * cellTick, cellTick, it, hit.line.drumVelocity) }
}

/** 음은 다음 음이 시작할 때까지 이어진다. */
private fun RhythmQuestion.melodyNotesOf(bar: Int, hits: Set<RhythmHit>): List<MelodyNote> =
    (hits.map { it.cell }.sorted() + cellCount).zipWithNext { cell, next ->
        MelodyNote(
            startTick = bar * TICKS_PER_BAR + cell * cellTick,
            lengthTick = (next - cell) * cellTick - MELODY_GAP_TICK,
            midi = melodyMidiAt(cell),
        )
    }

/** 음이 시작하지 않는 칸이면 그때 울리고 있는 음이다. 차례대로 얹으면 한 칸만 틀려도 그 뒤의 음이 모두 밀린다. */
private fun RhythmQuestion.melodyMidiAt(cell: Int): Int =
    melody.getValue(melody.keys.filter { it <= cell }.maxOrNull() ?: melody.keys.min())
