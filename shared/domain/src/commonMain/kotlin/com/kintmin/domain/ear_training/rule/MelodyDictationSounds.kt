package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.BEATS_PER_BAR
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BEAT
import com.kintmin.domain.ear_training.model.TimedStep
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore

private const val BPM = 90
private const val TICKS_PER_BAR = BEATS_PER_BAR * MelodyNote.TICKS_PER_BEAT
private const val CELL_TICK = MelodyNote.TICKS_PER_BEAT / CELLS_PER_BEAT

/** 으뜸음을 알려 주고 예비 박을 센 뒤 문제를 들려준다. */
val MelodyDictationQuestion.soundFromTonic: EarTestSound
    get() = soundOf(leadInNotes = EarTestLine().apply { playCadence(tonicMidi, tonality) }, melodies = listOf(answer))

val MelodyDictationQuestion.sound: EarTestSound get() = soundOf(leadInNotes = EarTestLine(), melodies = listOf(answer))

/** 찍은 멜로디 [chosen] 과 정답을 이어 들려준다. 저마다 예비 박이 앞선다. */
fun MelodyDictationQuestion.soundOfComparison(chosen: Map<Int, Int>): EarTestSound =
    soundOf(leadInNotes = EarTestLine(), melodies = listOf(chosen, answer))

private fun MelodyDictationQuestion.soundOf(leadInNotes: EarTestLine, melodies: List<Map<Int, Int>>): EarTestSound {
    // 화면에 세는 예비 박은 마디로 세므로 으뜸음을 알려 주는 소리도 마디를 채운다.
    val leadInBars = (leadInNotes.tick + TICKS_PER_BAR - 1) / TICKS_PER_BAR
    val countInBars = melodies.indices.map { leadInBars + it * (1 + barCount) }
    val melodyNotes = melodies.zip(countInBars).flatMap { (melody, countInBar) -> notesOf(melody, startTick = (countInBar + 1) * TICKS_PER_BAR) }
    val beats = countInBars.flatMap { countInBar ->
        (0..barCount).flatMap { HI_HAT_METRONOME.notesOf(bar = countInBar + it, isCountIn = it == 0) }
    }
    val score = MelodyScore(
        bpm = BPM,
        layers = listOf(
            // 떨림이 있는 소리는 음의 높이를 흔든다.
            MelodyNoteLayer(MelodyInstrument.SOFT_LEAD, leadInNotes.playedNotes + melodyNotes, volume = MELODY_OVER_HI_HAT_VOLUME),
            MelodyNoteLayer(HI_HAT_METRONOME.instrument, beats, volume = HI_HAT_METRONOME.volume),
        ),
    )
    return EarTestSound(
        score = score,
        leadInMs = score.msOf((leadInBars + 1) * TICKS_PER_BAR),
        countInBars = countInBars,
        steps = leadInNotes.steps + TimedStep(leadInNotes.tick, step = null),
        cellTick = CELL_TICK,
    )
}

/** 음은 다음 음이 시작할 때까지 이어진다. */
private fun MelodyDictationQuestion.notesOf(melody: Map<Int, Int>, startTick: Int): List<MelodyNote> =
    (melody.keys.sorted() + cellCount).zipWithNext { cell, next ->
        MelodyNote(
            startTick = startTick + cell * CELL_TICK,
            lengthTick = (next - cell) * CELL_TICK - MELODY_GAP_TICK,
            midi = midiOf(tonicMidi, melody.getValue(cell), tonality.leadingScale),
        )
    }
