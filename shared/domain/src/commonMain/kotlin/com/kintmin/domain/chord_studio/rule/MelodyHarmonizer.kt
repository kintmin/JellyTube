package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval.Companion.MAJOR_SIXTH
import com.kintmin.musictheory.Interval.Companion.MINOR_SECOND
import com.kintmin.musictheory.Interval.Companion.MINOR_THIRD
import com.kintmin.musictheory.Interval.Companion.PERFECT_FOURTH
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import com.kintmin.musictheory.Tonality

/**
 * 멜로디를 담는 비율에 견준 무게. 옛 노래와 팝(POP909) 270여 곡에 깔아 보고, 사람이 붙인 화음만큼 멜로디를 담고 자주 바뀌면서도
 * 테마마다 다르게 맞춘 것이다.
 */
private const val CLASH = 0.3
private const val LIKED_CHORD = 0.15
private const val FALLING_FIFTH = 0.05
private const val STAYING = 0.03

/** 붙일 자리부터 멜로디가 끝날 때까지 화음을 깐 곡. 멜로디에 맞는 화음 가운데서 이 테마의 흐름이 즐겨 쓰는 것을 먼저 고른다. */
fun SongTheme.harmonize(placement: ChordPlacement): ChordSample.Varied {
    val melodies = placement.melodiesUnder(plan.variation.pattern)
    val (home, scale) = melodies.first().homeFor(this)
    val liked = flows.flatMap { it.progression.movedTo(home.root).chords }
    val likes = TRIADS.map { triad -> liked.count { it.isBuiltOn(triad) } }
    val scores = melodies.map { melody ->
        TRIADS.zip(likes) { triad, like ->
            triad.shareOf(melody.under) - CLASH * triad.clashWith(melody) + LIKED_CHORD * like / likes.max()
        }
    }
    val options = melodies.map { melody -> TRIADS.indices.filter { TRIADS[it].staysIn(scale, melody) } }
    val triads = cheapestPath(options) { index, path, key ->
        val before = if (path == null) placement.preceding.lastOrNull() else TRIADS[path.key]
        val rootMove = before?.let { (TRIADS[key].root.pitchClass - it.root.pitchClass).mod(SEMITONES_PER_OCTAVE) }
        val moveScore = when {
            rootMove == PERFECT_FOURTH.semitones -> FALLING_FIFTH
            rootMove == 0 && before.isBuiltOn(TRIADS[key]) -> -STAYING
            else -> 0.0
        }
        -(scores[index][key] + moveScore)
    }.map(TRIADS::get)
    val chords = triads.zip(melodies) { triad, melody -> triad.coloredFrom(liked, scale, melody) }
    val tonality = Tonality(home.root, if (home.kind == ChordKind.MINOR) Scale.AEOLIAN else Scale.IONIAN)
    return songOver(progressionOf(chords, placement.preceding, tonality), placement)
}

/** 곡의 장음계에서 [theme] 의 장단에 맞는 으뜸화음과 그 장음계. 장음계가 여럿이면 으뜸화음의 음이 가장 많이 울리는 쪽이다. */
private fun HeardMelody.homeFor(theme: SongTheme): Pair<Chord, Set<Int>> {
    val themeHome = theme.flows.first().progression.home
    val isMinor = (themeHome.tonic + MINOR_THIRD).pitchClass in themeHome.pitchClasses
    return scales
        .map { (majorTonic, scale) ->
            val tonic = if (isMinor) (majorTonic + MAJOR_SIXTH.semitones) % SEMITONES_PER_OCTAVE else majorTonic
            TRIADS.first { it.root.pitchClass == tonic && it.kind == if (isMinor) ChordKind.MINOR else ChordKind.MAJOR } to scale
        }
        .maxBy { (home, _) -> home.shareOf(whole) }
}

/** [triad] 에 음을 더 얹은 것이거나 그 자체인가. */
private fun Chord.isBuiltOn(triad: Chord): Boolean =
    root.pitchClass == triad.root.pitchClass && pitchClasses.containsAll(triad.pitchClasses)

/**
 * 3화음에 [liked] 의 색을 입힌 것. 같은 근음에 쓴 색을 먼저 보고, 조를 벗어나거나 멜로디와 반음으로 더 부딪치는 색은 건너뛴다.
 * 모양이 정해진 색은 멜로디 아래로 내려 놓을 수 없어 쓰지 않는다.
 */
private fun Chord.coloredFrom(liked: List<Chord>, scale: Set<Int>, melody: HeardMelody): Chord =
    (liked.filter { it.root.pitchClass == root.pitchClass } + liked).asSequence()
        .filterNot { it.kind.isDefinedByShape }
        .map { copy(kind = it.kind).simplest }
        .firstOrNull { it.isBuiltOn(this) && it.staysIn(scale, melody) && it.clashWith(melody) <= clashWith(melody) }
        ?: this

/** 멜로디가 화음의 음 바로 반음 위에서 울리는 비율. */
private fun Chord.clashWith(melody: HeardMelody): Double =
    copy(root = root + MINOR_SECOND).shareOf(melody.under)
