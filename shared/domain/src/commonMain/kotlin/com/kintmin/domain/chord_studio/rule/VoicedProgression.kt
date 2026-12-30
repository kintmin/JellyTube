package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordChange
import com.kintmin.domain.chord_studio.model.ChordCue
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSetting
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.chord_studio.model.Tune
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

/** 박 하나. [start] 는 마디의 처음부터 잰다. */
internal data class Beat(val start: Int, val length: Int)

/**
 * 센박마다 묶어 세는 박의 길이. 네 박은 둘씩, 다섯 박은 셋과 둘로 센다. 일곱은 8분음표를 둘, 둘, 셋으로 세고, 반 칸짜리 화음도 마디
 * 선에 놓이도록 두 마디를 한 번에 센다.
 */
internal fun beatGroupsIn(beatsPerBar: Int): List<List<Int>> = when (beatsPerBar) {
    4 -> listOf(listOf(BEAT, BEAT), listOf(BEAT, BEAT))
    5 -> listOf(listOf(BEAT, BEAT, BEAT), listOf(BEAT, BEAT))
    7 -> listOf(listOf(BEAT, BEAT), listOf(BEAT + EIGHTH)).let { it + it }
    else -> listOf(List(beatsPerBar) { BEAT })
}

internal fun List<Int>.toBeats(): List<Beat> = zip(runningFold(0, Int::plus)) { length, start -> Beat(start, length) }

/** [chord] 가 울리기 시작하는 때. [isHeld] 면 앞에서 누른 것이 이어질 뿐이라 새로 치지 않는다. */
internal class VoicedCue(val startTick: Int, val chord: ChordVoices, val isHeld: Boolean = false)

/**
 * 화음을 친 것. 베이스와 나머지는 악기가 달라 따로 담는다. [chords] 는 칸마다 하나씩 시작 순서고, [endTick] 은 마지막 화음의 몫이 끝나는
 * 때다. [lead] 는 나머지가 화음이 바뀌는 때보다 앞당겨 울리는 만큼이다.
 */
internal class Phrase(
    val bass: List<MelodyNote>,
    val upper: List<MelodyNote>,
    val chords: List<VoicedCue>,
    val endTick: Int,
    val lead: Int = 0,
) {

    val strikes: List<VoicedCue> get() = chords.filterNot { it.isHeld }

    val cues: List<ChordCue> get() = strikes.map { ChordCue(it.startTick, it.chord.source.link) }

    /** 화음이 바뀌는 때는 두고 치는 음만 바꾼 것. */
    fun playing(bass: List<MelodyNote> = this.bass, upper: List<MelodyNote> = this.upper) = Phrase(bass, upper, chords, endTick, lead)
}

/** 가락과 반주가 같은 건반을 함께 누르면 하나로 합친다. 센 쪽을 따라야 가락이 묻히지 않는다. */
internal fun List<MelodyNote>.merged(): List<MelodyNote> = groupBy { it.startTick to it.midi }.values.map { same ->
    same.first().copy(lengthTick = same.maxOf { it.lengthTick }, velocity = same.maxOf { it.velocity })
}

/** 화음 하나가 치는 음을 모은다. 시작은 그 화음이 시작한 때부터 잰다. */
internal class NoteWriter(private val offset: Int) {

    private val bassNotes = mutableListOf<MelodyNote>()
    private val upperNotes = mutableListOf<MelodyNote>()

    val bass: List<MelodyNote> get() = bassNotes.merged()
    val upper: List<MelodyNote> get() = upperNotes.merged()

    fun play(start: Int, length: Int, key: Int, velocity: Int, gap: Int = RELEASE, cents: Int = 0) {
        upperNotes += noteOf(start, length, key, velocity, gap).copy(cents = cents)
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
 * 가락을 고칠 때마다 화음이 달라지면 무엇을 고쳤는지 들리지 않는다. [isBySlot] 이면 2.3.0 처럼 여러 칸에 걸친 화음을 칸마다 따로 놓고
 * 다시 친다.
 */
internal fun voicedProgressionOf(
    sample: ChordSample.Passage,
    placement: ChordPlacement? = null,
    random: Random = Random,
    isUnderTune: Boolean = (sample as? ChordSample.Varied)?.tune != null,
    pattern: ChordPattern = (sample as? ChordSample.Varied)?.variation?.pattern ?: ChordPattern.BLOCK,
    isBySlot: Boolean = false,
): VoicedProgression {
    val varied = sample as? ChordSample.Varied
    val voicing = varied?.variation?.voicing ?: ChordVoicing.CLOSE
    val setting = settingOf(placement, varied, pattern, voicing, isUnderTune)

    fun progressionOf(tonic: Int, scale: Set<Int>, place: (ChordVoicer) -> List<ChordVoices>): VoicedProgression {
        val voicer = ChordVoicer(voicing, scale, melodyBottom = setting.melodyBottom ?: TUNE_BOTTOM.takeIf { isUnderTune })
        return VoicedProgression(place(voicer), tonic, voicer, random, setting, tune = varied?.movedTune, isBySlot = isBySlot)
    }

    fun shaped(chords: List<List<Int>>): VoicedProgression {
        val tonic = chords.first().first() % SEMITONES_PER_OCTAVE
        return progressionOf(tonic, homeScaleOf(tonic, chords.first().toSet()).pitchClassesFrom(tonic)) {
            chords.mapIndexed { index, keys ->
                ChordVoices(VoicedKeys(keys.first(), keys.drop(1)), ChordSource(index), setting.holdTick)
            }
        }
    }

    fun placed(progression: ChordProgression): VoicedProgression {
        val home = progression.home
        return progressionOf(home.tonic.pitchClass, home.pitchClasses) { voicer ->
            val sources = progression.sources
            val chords = progression.chordsInSlots
            val before = progression.preceding.size
            val keys = if (isBySlot) {
                voicer.place(chords.take(before) + sources.map { ChordInSlot(before + it.slot, progression.chords[it.link]) }).drop(before)
            } else {
                voicer.place(chords).drop(before).let { placed -> sources.map { placed[it.link] } }
            }
            sources.zip(keys) { source, voiced ->
                val chord = progression.chords[source.link]
                ChordVoices(voiced, source, setting.holdTick, tones = chord.pitchClasses, root = chord.root.pitchClass)
            }
        }
    }

    return when (sample) {
        is ChordSample.Connected -> shaped(sample.connection.example.map { chord -> chord.map { it.midi } })
        is ChordSample.Single ->
            if (placement == null) shaped(listOf(sample.chord.shapeKeys)) else placed(ChordProgression(sample.chord))
        is ChordSample.Linked -> placed(sample.progression)
        is ChordSample.Varied -> placed(sample.progression)
    }
}

/** 맨 윗소리가 가락 구실을 하는가. 가락을 얹었거나 곡에 멜로디가 있으면 화음은 그 아래에서 받치기만 한다. */
internal fun ChordSample.Varied.hasTopLine(placement: ChordPlacement?): Boolean =
    tune == null && settingOf(placement, this, variation.pattern, variation.voicing, isUnderTune = false).melodyBottom == null

/** 다시 연 화음은 처음 칠 때 곡에서 따른 것을 지켜야, 바꾸지 않은 화음의 음표가 그대로 남는다. 그새 곡에 멜로디가 늘었을 수 있다. */
private fun settingOf(
    placement: ChordPlacement?,
    varied: ChordSample.Varied?,
    pattern: ChordPattern,
    voicing: ChordVoicing,
    isUnderTune: Boolean,
): ChordSetting {
    val beatsPerBar = placement?.score?.beatsPerBar ?: MelodyScore.DEFAULT_BEATS_PER_BAR
    val current = ChordSetting(
        beatsPerBar = beatsPerBar,
        holdTick = if (placement == null && !isUnderTune) 2 * BEAT else beatsPerBar * BEAT,
        melodyBottom = placement?.melodyBottom,
        // 가락을 얹었으면 그 가락을 따른다.
        melody = placement?.takeIf { varied != null && varied.tune == null && varied.variation.followsMelody }?.melodyFromStart.orEmpty(),
    )
    val section = placement?.section ?: return current
    val before = section.song
    val rhythm = if (pattern == before.variation.pattern) section.setting else current
    val room = if (voicing == before.variation.voicing) section.setting else current
    val isHeardAlready = before.tune == null && before.variation.followsMelody &&
        varied?.variation?.change == before.variation.change && pattern == before.variation.pattern
    val melody = if (isHeardAlready) {
        section.setting.melody + current.melody.filter { it.startTick >= section.lengthTick }
    } else {
        current.melody
    }
    return rhythm.copy(melodyBottom = room.melodyBottom, melody = melody)
}

/** 앞에서 이미 울린 화음부터 차례로, 놓을 화음과 그것이 시작하는 칸. */
internal val ChordProgression.chordsInSlots: List<ChordInSlot>
    get() {
        // 네 칸짜리 토막으로 자르느라 늘인 만큼보다 짧아진 화음이 있을 수 있다.
        val starts = links.runningFold(0) { half, link -> half + (link.halves - link.stretch).coerceAtLeast(0) }
        return preceding.mapIndexed(::ChordInSlot) + links.zip(starts) { link, start ->
            ChordInSlot(preceding.size + start / LinkedChord.HALVES_IN_SLOT, link.chord, link.direction)
        }
    }

/** 화음마다 놓일 칸. 한 칸보다 길면 칸마다 한 번씩, 짧으면 한 칸을 둘이 나눠 담는다. */
private val ChordProgression.sources: List<ChordSource>
    get() = links.flatMapIndexed { index, link -> List(link.halves) { index } }
        .chunked(LinkedChord.HALVES_IN_SLOT)
        .flatMapIndexed { slot, halves ->
            halves.distinct().mapIndexed { half, link ->
                ChordSource(
                    link, slot,
                    isLater = half > 0,
                    isReturn = half == 0 && slot in returnSlots,
                    endsHalfway = halves.size < LinkedChord.HALVES_IN_SLOT,
                )
            }
        }

/**
 * 칠 자리까지 정해진 이은 화음. [tonic] 은 으뜸음의 종류고, 화음을 바꾼 뒤에도 바꾸기 전의 것이다. [scale] 은 화음에 없는 음을
 * 고를 때 먼저 보는 음계다. [tune] 은 위에 얹을 가락이다. [following] 은 화음마다 그 뒤에 무엇이 울리는지 볼 때만 [chords] 대신 본다.
 */
internal class VoicedProgression(
    val chords: List<ChordVoices>,
    val tonic: Int,
    val voicer: ChordVoicer,
    val random: Random,
    val setting: ChordSetting,
    val scale: Set<Int> = voicer.scale,
    val tune: Tune? = null,
    private val following: List<ChordVoices> = chords,
    val isBySlot: Boolean = false,
) {

    val beatsPerBar: Int = setting.beatsPerBar

    /** 화음 하나의 몫. 한 마디고, 일곱으로 세면 두 마디다. */
    val bar: Int = beatsPerBar * BEAT
    val beats: List<Beat> = beatGroupsIn(beatsPerBar).flatten().toBeats()

    /** 센박에서 다음 센박까지. */
    val strongBeats: List<Beat> = beatGroupsIn(beatsPerBar).map { it.sum() }.toBeats()

    /** 마디를 둘 넘게 나눠 치는 자리. 세 박은 둘과 하나로 나눈다. */
    val strikes: List<Beat> = if (strongBeats.size > 1) strongBeats else listOf(2 * BEAT, bar - 2 * BEAT).toBeats()

    /** 마디의 처음부터 잰 [tick] 이 센박인가. */
    fun isStrong(tick: Int): Boolean = strongBeats.any { it.start == tick }

    fun withChords(chords: List<ChordVoices>, scale: Set<Int> = this.scale, following: List<ChordVoices> = chords) =
        VoicedProgression(chords, tonic, voicer, random, setting, scale, tune, following, isBySlot)

    /** [index] 번째 화음 바로 뒤에 울리는 화음. */
    fun nextOf(index: Int): ChordVoices? = following.getOrNull(index + 1)

    fun ChordVoices.changedTo(
        keys: VoicedKeys,
        length: Int = bar,
        tones: Set<Int> = keys.pitchClasses,
        root: Int = keys.bass % SEMITONES_PER_OCTAVE,
    ) = ChordVoices(keys, source, length, tones, root)

    /** 같은 화음을 [length] 만큼 울린다. */
    fun ChordVoices.lasting(length: Int) = ChordVoices(keys, source, length, tones, root)

    /** 이 화음으로 넘어가느라 바로 앞에 끼우는 화음. */
    fun ChordVoices.approachedBy(keys: VoicedKeys, length: Int, tones: Set<Int> = keys.pitchClasses) =
        ChordVoices(keys, source.copy(isApproach = true, isReturn = false, endsHalfway = false), length, tones)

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
            endTick = starts.last(),
        )
    }
}
