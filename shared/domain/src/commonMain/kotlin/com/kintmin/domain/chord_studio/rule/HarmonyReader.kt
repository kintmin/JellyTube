package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Interval.Companion.MAJOR_SIXTH
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/** 화음 하나가 울리는 동안. 화음을 붙이지 않은 데는 마디 하나씩이고 [tones] 가 없다. */
internal class Harmony(val ticks: IntRange, val tones: Set<Int>?, val scale: Set<Int>) {
    val endTick: Int get() = ticks.last + 1
}

/** 곡의 처음부터 [endTick] 까지 차례로 울리는 화음. */
internal fun MelodyScore.harmoniesUntil(endTick: Int): List<Harmony> {
    val known = chordSections.flatMap(::harmoniesOf)
    val scale = heardScale
    val bars = 0..endTick + ticksPerBar step ticksPerBar
    val unknown = (known.flatMap { listOf(it.ticks.first, it.endTick) } + bars).distinct().sorted()
        .zipWithNext { start, end -> start until end }
        .filter { gap -> known.none { gap.first in it.ticks } }
    return (known + unknown.map { Harmony(it, tones = null, scale) }).sortedBy { it.ticks.first }
}

private fun MelodyScore.harmoniesOf(section: ChordSection): List<Harmony> {
    val placement = ChordPlacement(this, layerIndex = null, startTick = section.startTick, section = section)
    val played = voicedProgressionOf(section.song, placement).playedBy(section.song.variation)
    return played.spansOf(ChordRole.CHORDS).map { span ->
        val chord = span.chord
        Harmony(
            ticks = section.startTick + span.ticks.first..section.startTick + span.ticks.last,
            tones = chord.tones,
            scale = scaleOver(chord.bass % SEMITONES_PER_OCTAVE, chord.tones, played.progression.scale),
        )
    }
}

/** 곡의 음을 가장 많이 담는 장음계. 여럿이면 그 으뜸화음이나 나란한 단조의 으뜸화음이 가장 많이 울리는 것이다. */
private val MelodyScore.heardScale: Set<Int>
    get() {
        val whole = toneTicksIn(listOf(0 until Int.MAX_VALUE))
        val scales = HeardMelody(under = whole, whole = whole).scales
        return scales.maxBy { (tonic, scale) ->
            val homes = listOf(tonic, (tonic + MAJOR_SIXTH.semitones) % SEMITONES_PER_OCTAVE)
            TRIADS.filter { it.root.pitchClass in homes && scale.containsAll(it.pitchClasses) }.maxOf { it.shareOf(whole) }
        }.value
    }
