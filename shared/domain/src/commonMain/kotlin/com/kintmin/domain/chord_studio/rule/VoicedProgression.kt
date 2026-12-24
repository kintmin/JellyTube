package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordChange
import com.kintmin.domain.chord_studio.model.ChordCue
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import kotlin.random.Random

internal const val BEAT = TICKS_PER_BEAT
internal const val EIGHTH = BEAT / 2
internal const val SIXTEENTH = BEAT / 4
internal const val TRIPLET = BEAT / 3

/** 음의 세기. 박자가 들리도록 센 음과 여린 음을 가른다. */
internal const val ACCENT = 118
internal const val STRONG = 104
internal const val NORMAL = 88
internal const val SOFT = 74
internal const val FAINT = 58

/** 신스에서 가장 긴 여음 50ms 를 150 BPM 으로 잰 것이다. 그보다 빠른 곡에서는 여음이 겹치고, 신스가 여음부터 끊는다. */
private const val RELEASE = BEAT / 8

internal class Phrase(val notes: List<MelodyNote>, val cues: List<ChordCue>)

/** 가락과 반주가 같은 건반을 함께 누르면 하나로 합친다. 센 쪽을 따라야 가락이 묻히지 않는다. */
private fun List<MelodyNote>.merged(): List<MelodyNote> = groupBy { it.startTick to it.midi }.values.map { same ->
    same.first().copy(lengthTick = same.maxOf { it.lengthTick }, velocity = same.maxOf { it.velocity })
}

/** 화음 하나가 치는 음을 모은다. 시작은 그 화음이 시작한 때부터 잰다. */
internal class NoteWriter(private val offset: Int) {

    val notes = mutableListOf<MelodyNote>()

    /** [gap] 만큼 일찍 끊는다. 여음이 다음 음과 겹치면 신스가 한꺼번에 내는 소리 수를 넘는다. */
    fun play(start: Int, length: Int, key: Int, velocity: Int, gap: Int = RELEASE) {
        notes += MelodyNote(offset + start, length - gap, key.onKeyboard(), velocity)
    }

    fun play(start: Int, length: Int, keys: List<Int>, velocity: Int) = keys.forEach { play(start, length, it, velocity) }
}

internal fun voicedProgressionOf(
    chords: List<List<Pitch>>,
    random: Random = Random,
    beatsPerBar: Int = MelodyScore.DEFAULT_BEATS_PER_BAR,
    holdTick: Int = 2 * BEAT,
): VoicedProgression {
    val voices = chords.mapIndexed { index, chord -> ChordVoices(chord.map { it.midi }, source = index, length = holdTick) }
    return VoicedProgression(voices, tonic = voices.first().bass % SEMITONES_PER_OCTAVE, random, beatsPerBar, holdTick)
}

/**
 * 칠 자리까지 정해진 이은 화음. [tonic] 은 으뜸음의 종류고, 화음을 바꾼 뒤에도 바꾸기 전의 것이다. [holdTick] 은 화음을
 * 그대로 칠 때 한 번에 누르고 있는 길이다.
 */
internal class VoicedProgression(
    val chords: List<ChordVoices>,
    val tonic: Int,
    val random: Random,
    val beatsPerBar: Int,
    val holdTick: Int,
) {

    /** 한 마디의 길이. */
    val bar: Int = beatsPerBar * BEAT

    /** 센박에서 다음 센박까지. 네 박은 첫째와 셋째 박이 세고, 세 박은 첫 박만 세다. */
    val strongEvery: Int = if (beatsPerBar == 4) 2 * BEAT else bar

    /** 마디의 처음부터 잰 [tick] 이 센박인가. */
    fun isStrong(tick: Int): Boolean = tick % strongEvery == 0

    /** 첫 화음이 단조면 자연단음계, 아니면 장음계. 화음에 없는 음을 고를 때 여기 든 것을 먼저 쓴다. */
    val scale: Set<Int> = chords.first().pitchClasses.map { (it - tonic).mod(SEMITONES_PER_OCTAVE) }.let { first ->
        val home = if (3 in first && 4 !in first) Scale.AEOLIAN else Scale.IONIAN
        home.pitchClasses.map { (it + tonic) % SEMITONES_PER_OCTAVE }.toSet()
    }

    fun withChords(chords: List<ChordVoices>) = VoicedProgression(chords, tonic, random, beatsPerBar, holdTick)

    fun ChordVoices.changedTo(keys: List<Int>, length: Int = bar) = ChordVoices(keys, source, length)

    fun changedBy(change: ChordChange): VoicedProgression = withChords(
        when (change) {
            is ScaleChange -> movedInto(change.scale)
            is ChordSubstitution -> substitutedWith(change)
        },
    )

    /** 화음마다 [length] 만큼씩 친다. */
    fun eachChord(length: Int = bar, play: NoteWriter.(chord: ChordVoices) -> Unit): Phrase =
        eachChordIndexed(length) { _, chord -> play(chord) }

    fun eachChordIndexed(length: Int = bar, play: NoteWriter.(index: Int, chord: ChordVoices) -> Unit): Phrase =
        eachChordIndexed({ length }, play)

    fun eachChordIndexed(
        lengthOf: (ChordVoices) -> Int,
        play: NoteWriter.(index: Int, chord: ChordVoices) -> Unit,
    ): Phrase {
        val starts = chords.runningFold(0) { start, chord -> start + lengthOf(chord) }
        return Phrase(
            notes = chords.flatMapIndexed { index, chord -> NoteWriter(starts[index]).apply { play(index, chord) }.notes.merged() },
            cues = chords.mapIndexed { index, chord -> ChordCue(starts[index], chord.source) },
        )
    }
}
