package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordChange
import com.kintmin.domain.chord_studio.model.ChordCue
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNote.Companion.TICKS_PER_BEAT
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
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
internal const val RELEASE = BEAT / 8

/** [chord] 가 울리기 시작하는 때. */
internal class VoicedCue(val startTick: Int, val chord: ChordVoices)

/** 화음을 친 것. 베이스와 나머지는 악기가 달라 따로 담는다. [chords] 는 시작 순서다. */
internal class Phrase(val bass: List<MelodyNote>, val upper: List<MelodyNote>, val chords: List<VoicedCue>) {

    val cues: List<ChordCue> get() = chords.map { ChordCue(it.startTick, it.chord.source) }
}

/** 가락과 반주가 같은 건반을 함께 누르면 하나로 합친다. 센 쪽을 따라야 가락이 묻히지 않는다. */
private fun List<MelodyNote>.merged(): List<MelodyNote> = groupBy { it.startTick to it.midi }.values.map { same ->
    same.first().copy(lengthTick = same.maxOf { it.lengthTick }, velocity = same.maxOf { it.velocity })
}

/** 화음 하나가 치는 음을 모은다. 시작은 그 화음이 시작한 때부터 잰다. */
internal class NoteWriter(private val offset: Int) {

    private val bassNotes = mutableListOf<MelodyNote>()
    private val upperNotes = mutableListOf<MelodyNote>()

    val bass: List<MelodyNote> get() = bassNotes.merged()
    val upper: List<MelodyNote> get() = upperNotes.merged()

    fun play(start: Int, length: Int, key: Int, velocity: Int, gap: Int = RELEASE) {
        upperNotes += noteOf(start, length, key, velocity, gap)
    }

    fun play(start: Int, length: Int, keys: List<Int>, velocity: Int) = keys.forEach { play(start, length, it, velocity) }

    fun playBass(start: Int, length: Int, key: Int, velocity: Int) {
        bassNotes += noteOf(start, length, key, velocity, RELEASE)
    }

    /** 베이스와 나머지를 함께 누른다. */
    fun play(start: Int, length: Int, chord: ChordVoices, velocity: Int) {
        playBass(start, length, chord.bass, velocity)
        play(start, length, chord.upper, velocity)
    }

    /** [gap] 만큼 일찍 끊는다. 여음이 다음 음과 겹치면 신스가 한꺼번에 내는 소리 수를 넘는다. */
    private fun noteOf(start: Int, length: Int, key: Int, velocity: Int, gap: Int) =
        MelodyNote(offset + start, length - gap, key.onKeyboard(), velocity)
}

/**
 * [placement] 에 붙일 것이면 그 곡의 박자로, 거기 있는 멜로디 아래에 놓는다. 가락을 얹을 것이면 어떤 가락이든 같은 자리에 놓는다.
 * 가락을 고칠 때마다 화음이 달라지면 무엇을 고쳤는지 들리지 않는다.
 */
internal fun voicedProgressionOf(
    sample: ChordSample,
    placement: ChordPlacement? = null,
    random: Random = Random,
    isUnderTune: Boolean = (sample as? ChordSample.Varied)?.tune != null,
): VoicedProgression {
    val voicing = (sample as? ChordSample.Varied)?.variation?.voicing ?: ChordVoicing.CLOSE
    val beatsPerBar = placement?.score?.beatsPerBar ?: MelodyScore.DEFAULT_BEATS_PER_BAR
    val holdTick = if (placement == null && !isUnderTune) 2 * BEAT else beatsPerBar * BEAT
    val melodyBottom = placement?.melodyBottom ?: TUNE_BOTTOM.takeIf { isUnderTune }

    fun progressionOf(tonic: Int, scale: Set<Int>, place: (ChordVoicer) -> List<ChordVoices>): VoicedProgression {
        val voicer = ChordVoicer(voicing, scale, melodyBottom)
        return VoicedProgression(place(voicer), tonic, voicer, random, beatsPerBar, holdTick)
    }

    fun shaped(chords: List<List<Int>>): VoicedProgression {
        val tonic = chords.first().first() % SEMITONES_PER_OCTAVE
        return progressionOf(tonic, homeScaleOf(tonic, chords.first().toSet())) {
            chords.mapIndexed { index, keys -> ChordVoices(VoicedKeys(keys.first(), keys.drop(1)), source = index, holdTick) }
        }
    }

    fun placed(progression: ChordProgression, from: Int = 0): VoicedProgression {
        val tonic = progression.tonic.pitchClass
        val scale = progression.tonality?.pitchClasses ?: homeScaleOf(tonic, progression.chords.first().pitchClasses)
        return progressionOf(tonic, scale) { voicer ->
            voicer.place(progression.allChords).drop(progression.preceding.size + from).mapIndexed { index, keys ->
                ChordVoices(keys, source = index, holdTick, tones = progression.chords[from + index].pitchClasses)
            }
        }
    }

    return when (sample) {
        is ChordSample.Connected -> shaped(sample.connection.example.map { chord -> chord.map { it.midi } })
        is ChordSample.Single ->
            if (placement == null) shaped(listOf(sample.chord.shapeKeys)) else placed(ChordProgression(sample.chord))
        is ChordSample.Linked -> placed(sample.progression, sample.from)
        is ChordSample.Varied -> placed(sample.progression)
    }
}

/**
 * 칠 자리까지 정해진 이은 화음. [tonic] 은 으뜸음의 종류고, 화음을 바꾼 뒤에도 바꾸기 전의 것이다. [holdTick] 은 화음을
 * 그대로 칠 때 한 번에 누르고 있는 길이고, [scale] 은 화음에 없는 음을 고를 때 먼저 보는 음계다.
 */
internal class VoicedProgression(
    val chords: List<ChordVoices>,
    val tonic: Int,
    val voicer: ChordVoicer,
    val random: Random,
    val beatsPerBar: Int,
    val holdTick: Int,
    val scale: Set<Int> = voicer.scale,
) {

    /** 한 마디의 길이. */
    val bar: Int = beatsPerBar * BEAT

    /** 센박에서 다음 센박까지. 네 박은 첫째와 셋째 박이 세고, 세 박은 첫 박만 세다. */
    val strongEvery: Int = if (beatsPerBar == 4) 2 * BEAT else bar

    /** 마디의 처음부터 잰 [tick] 이 센박인가. */
    fun isStrong(tick: Int): Boolean = tick % strongEvery == 0

    fun withChords(chords: List<ChordVoices>, scale: Set<Int> = this.scale) =
        VoicedProgression(chords, tonic, voicer, random, beatsPerBar, holdTick, scale)

    fun ChordVoices.changedTo(keys: VoicedKeys, length: Int = bar, tones: Set<Int> = keys.pitchClasses) =
        ChordVoices(keys, source, length, tones)

    /** 같은 화음을 [length] 만큼 울린다. */
    fun ChordVoices.lasting(length: Int) = ChordVoices(keys, source, length, tones)

    /** 윗소리에서 고른 [count] 개. 모자라면 멜로디 아래까지 위로, 그다음 베이스까지 아래로 잇는다. */
    fun ChordVoices.tones(count: Int, highest: Int = HIGHEST_KEY): List<Int> {
        val picked = upper.thinTo(count)
        val roof = voicer.melodyBottom?.minus(1) ?: highest
        return picked.filledTo(count, this, (picked.last() + 1..roof) + (picked.last() - 1 downTo bass) + (roof + 1..highest))
    }

    /** 맨 윗소리 아래에서 고른 [count] 개. */
    fun ChordVoices.innerTones(count: Int): List<Int> {
        val picked = inner.thinTo(count)
        return picked.filledTo(count, this, (picked.last() + 1 until top) + (picked.last() - 1 downTo bass))
    }

    private fun List<Int>.filledTo(count: Int, chord: ChordVoices, more: List<Int>): List<Int> =
        (this + more.filter { it in chord && it !in this }.take(count - size)).sorted().spreadTo(count)

    fun changedBy(change: ChordChange): VoicedProgression = when (change) {
        is ScaleChange -> withChords(movedInto(change.scale), scale = change.scale.pitchClassesFrom(tonic))
        is ChordSubstitution -> withChords(substitutedWith(change))
    }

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
        val written = chords.mapIndexed { index, chord -> NoteWriter(starts[index]).apply { play(index, chord) } }
        return Phrase(
            bass = written.flatMap { it.bass },
            upper = written.flatMap { it.upper },
            chords = chords.mapIndexed { index, chord -> VoicedCue(starts[index], chord) },
        )
    }
}
