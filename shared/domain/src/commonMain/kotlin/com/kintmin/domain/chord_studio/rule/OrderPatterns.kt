package com.kintmin.domain.chord_studio.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.roundToInt

private const val WHOLE_TONE = 2

/** 센박마다 다음 화음으로 넘어가며 차례로 짚는 한 줄 가락. 뒤집거나 늘려도 알아들을 수 있게 겹치는 음을 두지 않는다. */
private fun VoicedProgression.line(): Phrase = eachChord(length = strongEvery) { chord ->
    chord.tones(strongEvery / EIGHTH, highest = HIGHEST_KEY - WHOLE_TONE).forEachIndexed { index, key ->
        play(index * EIGHTH, EIGHTH, key, if (index == 0) ACCENT else NORMAL)
    }
}

internal fun VoicedProgression.retrograde(): Phrase {
    val line = line()
    return Phrase(
        notes = line.notes.zip(line.notes.asReversed()) { slot, note -> slot.copy(midi = note.midi) },
        cues = line.cues.zip(line.cues.asReversed()) { slot, cue -> slot.copy(chordIndex = cue.chordIndex) },
    )
}

/** 첫 음을 거울 삼아 뒤집고, 건반 가운데로 옥타브를 옮긴다. */
internal fun VoicedProgression.melodicInversion(): Phrase {
    val line = line()
    val axis = line.notes.first().midi
    val inverted = line.notes.map { 2 * axis - it.midi }
    val keyboardCenter = (LOWEST_KEY + HIGHEST_KEY) / 2.0
    val octaves = ((keyboardCenter - (inverted.min() + inverted.max()) / 2.0) / SEMITONES_PER_OCTAVE).roundToInt()
    val shifted = inverted.map { (it + octaves * SEMITONES_PER_OCTAVE).onKeyboard() }
    return Phrase(line.notes.zip(shifted) { note, key -> note.copy(midi = key) }, line.cues)
}

internal fun VoicedProgression.augmentation(): Phrase = line().retimed { it * 2 }

/** 절반이 되면 금세 끝나므로 두 번 친다. */
internal fun VoicedProgression.diminution(): Phrase =
    line().retimed { it / 2 }.thenAgain(after = chords.size * strongEvery / 2)

internal fun VoicedProgression.fragmentation() = eachChord { chord ->
    val tones = chord.tones(4)
    listOf(0, 1, 2, 3, 0, 1, 0, 1).take(bar / EIGHTH).forEachIndexed { index, tone ->
        play(index * EIGHTH, EIGHTH, tones[tone], if (index in listOf(0, 4, 6)) ACCENT else NORMAL)
    }
}

internal fun VoicedProgression.sequence(): Phrase = line().thenAgain(after = chords.size * strongEvery, transposedBy = WHOLE_TONE)

/** 같은 저음 위에서 한 번은 화음을, 다음은 8분음표를, 그다음은 16분음표를 친다. */
internal fun VoicedProgression.chaconne() = withChords(List(3) { chords }.flatten()).eachChordIndexed(length = 3 * BEAT) { index, chord ->
    val ladder = chord.ladder(from = chord.upper.first().coerceAtMost(76))
    play(0, 3 * BEAT, chord.lowBass, STRONG)
    when (index / chords.size) {
        0 -> play(0, 3 * BEAT, chord.upper.thinTo(6), NORMAL)
        1 -> listOf(0, 1, 2, 3, 2, 1).forEachIndexed { step, rung ->
            play(step * EIGHTH, EIGHTH, ladder[rung], if (step % 2 == 0) STRONG else SOFT)
        }
        else -> repeat(3) { beat ->
            val home = ladder[beat]
            listOf(home, neighborOf(home, chord) ?: ladder[beat + 1], home, ladder[beat + 1]).forEachIndexed { step, key ->
                play(beat * BEAT + step * SIXTEENTH, SIXTEENTH, key, if (step == 0) STRONG else NORMAL)
            }
        }
    }
}

private fun Phrase.retimed(ticks: (Int) -> Int) = Phrase(
    notes = notes.map { it.copy(startTick = ticks(it.startTick), lengthTick = ticks(it.lengthTick)) },
    cues = cues.map { it.copy(startTick = ticks(it.startTick)) },
)

private fun Phrase.thenAgain(after: Int, transposedBy: Int = 0) = Phrase(
    notes = notes + notes.map { it.copy(startTick = it.startTick + after, midi = it.midi + transposedBy) },
    cues = cues + cues.map { it.copy(startTick = it.startTick + after) },
)
