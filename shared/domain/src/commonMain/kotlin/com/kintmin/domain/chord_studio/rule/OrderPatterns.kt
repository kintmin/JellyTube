package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.roundToInt

private const val WHOLE_TONE = 2

/** 한 줄 가락이 화음 하나에 머무는 길이. 네 박에서만 반 마디마다 넘어간다. */
private val VoicedProgression.lineTick: Int get() = if (beatsPerBar == 4) 2 * BEAT else MelodyScore.ticksPerBarOf(beatsPerBar)

/** 화음마다 차례로 짚는 한 줄 가락과 베이스. 뒤집거나 늘려도 알아들을 수 있게 가락에는 겹치는 음을 두지 않는다. */
private fun VoicedProgression.line(): Phrase = eachChord(length = lineTick) { chord ->
    playBass(0, lineTick, chord.bass, NORMAL)
    chord.tones(lineTick / EIGHTH, highest = HIGHEST_KEY - WHOLE_TONE).forEachIndexed { index, key ->
        play(index * EIGHTH, EIGHTH, key, if (index == 0) ACCENT else NORMAL)
    }
}

internal fun VoicedProgression.retrograde(): Phrase {
    val line = line()
    return Phrase(
        bass = line.bass.backwards(),
        upper = line.upper.backwards(),
        chords = line.chords.zip(line.chords.asReversed()) { slot, cue -> VoicedCue(slot.startTick, cue.chord) },
        endTick = line.endTick,
    )
}

private fun List<MelodyNote>.backwards() = zip(asReversed()) { slot, note -> slot.copy(midi = note.midi) }

/** 첫 음을 거울 삼아 뒤집고, 건반 가운데로 옥타브를 옮긴다. 뒤집은 가락은 다른 화음이 되므로 베이스를 두지 않는다. */
internal fun VoicedProgression.melodicInversion(): Phrase {
    val line = line()
    val axis = line.upper.first().midi
    val inverted = line.upper.map { 2 * axis - it.midi }
    val keyboardCenter = (LOWEST_KEY + HIGHEST_KEY) / 2.0
    val octaves = ((keyboardCenter - (inverted.min() + inverted.max()) / 2.0) / SEMITONES_PER_OCTAVE).roundToInt()
    val shifted = inverted.map { (it + octaves * SEMITONES_PER_OCTAVE).onKeyboard() }
    return Phrase(
        bass = emptyList(),
        upper = line.upper.zip(shifted) { note, key -> note.copy(midi = key) },
        chords = line.chords.zip(shifted.chunked(lineTick / EIGHTH)) { cue, keys ->
            VoicedCue(cue.startTick, cue.chord.changedTo(VoicedKeys(keys.min(), keys)))
        },
        endTick = line.endTick,
    )
}

internal fun VoicedProgression.augmentation(): Phrase = line().retimed { it * 2 }

/** 절반이 되면 금세 끝나므로 두 번 친다. */
internal fun VoicedProgression.diminution(): Phrase = line().retimed { it / 2 }.thenAgain()

internal fun VoicedProgression.fragmentation() = eachChord { chord ->
    val tones = chord.tones(4)
    playBass(0, bar, chord.bass, NORMAL)
    repeat(bar / EIGHTH) { index ->
        val tone = if (index < tones.size) index else index % 2
        play(index * EIGHTH, EIGHTH, tones[tone], if (tone == 0) ACCENT else NORMAL)
    }
}

internal fun VoicedProgression.sequence(): Phrase = line().thenAgain(transposedBy = WHOLE_TONE)

/** 같은 베이스 위에서 한 번은 화음을, 다음은 8분음표를, 그다음은 16분음표를 친다. */
internal fun VoicedProgression.chaconne() = withChords(List(3) { chords }.flatten()).eachChordIndexed(length = 3 * BEAT) { index, chord ->
    val ladder = chord.ladder(from = chord.upper.first().coerceAtMost(76))
    playBass(0, 3 * BEAT, chord.bass, STRONG)
    when (index / chords.size) {
        0 -> play(0, 3 * BEAT, chord.upper, NORMAL)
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

private fun Phrase.retimed(ticks: (Int) -> Int): Phrase {
    fun List<MelodyNote>.retimed() = map { it.copy(startTick = ticks(it.startTick), lengthTick = ticks(it.lengthTick)) }
    return Phrase(bass.retimed(), upper.retimed(), chords.map { VoicedCue(ticks(it.startTick), it.chord) }, ticks(endTick))
}

private fun Phrase.thenAgain(transposedBy: Int = 0): Phrase {
    fun List<MelodyNote>.thenAgain() = this + map { it.copy(startTick = it.startTick + endTick, midi = it.midi + transposedBy) }
    val again = chords.map { VoicedCue(it.startTick + endTick, it.chord.transposedBy(transposedBy)) }
    return Phrase(bass.thenAgain(), upper.thenAgain(), chords + again, 2 * endTick)
}
