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

/** 띄엄띄엄 치는 드럼만 들려주므로, 여러 악기가 함께 울리는 문제와 비슷하게 들리려면 키워야 한다. */
private const val DRUMS_VOLUME = 2f

private const val TICKS_PER_BAR = BEATS * MelodyNote.TICKS_PER_BEAT

/** 맞힐 소리와 같은 갈래의 소리로 박을 알리면 맞힐 리듬의 일부로 들린다. */
private val RhythmTest.metronome: Metronome
    get() = when (this) {
        RhythmTest.DRUMS -> TONE_METRONOME
        RhythmTest.MELODY -> HI_HAT_METRONOME
    }

/** 폰 스피커는 낮은 소리를 거의 내지 못해, 같은 세기로 치면 킥이 스네어에 묻힌다. */
private val RhythmLine.drumVelocity: Int get() = if (this == RhythmLine.KICK) 127 else 70

/** 예비 박 한 마디 뒤에 문제를 들려준다. */
val RhythmQuestion.sound: EarTestSound get() = soundOfBars(listOf(emptySet(), answer))

val RhythmQuestion.soundWithoutCountIn: EarTestSound get() = soundOfBars(listOf(answer))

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
                RhythmTest.DRUMS -> MelodyNoteLayer(MelodyInstrument.ACOUSTIC_DRUMS, bars.flatMapIndexed(::drumNotesOf), volume = DRUMS_VOLUME)
                RhythmTest.MELODY -> MelodyNoteLayer(
                    EAR_TEST_INSTRUMENT,
                    bars.flatMapIndexed(::melodyNotesOf),
                    volume = MELODY_OVER_HI_HAT_VOLUME,
                )
            },
            MelodyNoteLayer(
                metronome.instrument,
                bars.flatMapIndexed { bar, hits -> metronome.notesOf(bar, isCountIn = hits.isEmpty()) },
                volume = metronome.volume,
            ),
        ),
    )
    val countInBars = bars.indices.filter { bars[it].isEmpty() }
    return EarTestSound(
        score = score,
        leadInMs = if (0 in countInBars) score.msOf(TICKS_PER_BAR) else 0,
        countInBars = countInBars,
        cellTick = cellTick,
    )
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
