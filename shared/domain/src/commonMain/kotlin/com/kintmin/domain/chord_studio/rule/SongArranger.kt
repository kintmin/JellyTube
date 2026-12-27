package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.ContrastFlow
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.LinkedChord.Companion.HALVES_IN_SLOT
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.chord_studio.model.SongForm
import com.kintmin.domain.chord_studio.model.SongPart
import com.kintmin.domain.chord_studio.model.SongPartKind
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale

private const val SLOTS_IN_INTRO = 4
private const val SLOTS_IN_OUTRO = 2

/** 음을 한꺼번에 눌러 치는 방식과 하나씩 펼쳐 치는 방식 가운데, 더 촘촘히 칠 수 있는 것. */
private val STRUCK_PATTERNS = setOf(
    ChordPattern.BLOCK, ChordPattern.INVERSIONS, ChordPattern.PEDAL_POINT, ChordPattern.OMITTED_THIRD,
    ChordPattern.OFF_BEAT, ChordPattern.ANTICIPATION, ChordPattern.TRESILLO, ChordPattern.HABANERA,
)
private val BROKEN_PATTERNS = setOf(ChordPattern.UP_AND_DOWN, ChordPattern.ALBERTI_BASS, ChordPattern.NOCTURNE)

private val SongForm.kinds: List<SongPartKind>
    get() = when (this) {
        SongForm.VERSE_CHORUS -> listOf(
            SongPartKind.INTRO, SongPartKind.THEME, SongPartKind.CONTRAST, SongPartKind.THEME, SongPartKind.CONTRAST, SongPartKind.OUTRO,
        )
        SongForm.TERNARY ->
            listOf(SongPartKind.INTRO, SongPartKind.THEME, SongPartKind.CONTRAST, SongPartKind.THEME, SongPartKind.OUTRO)
        SongForm.AABA -> listOf(
            SongPartKind.INTRO, SongPartKind.THEME, SongPartKind.THEME, SongPartKind.CONTRAST, SongPartKind.THEME, SongPartKind.OUTRO,
        )
        SongForm.RONDO -> listOf(
            SongPartKind.INTRO, SongPartKind.THEME, SongPartKind.CONTRAST, SongPartKind.THEME, SongPartKind.EPISODE, SongPartKind.THEME,
            SongPartKind.OUTRO,
        )
        SongForm.VARIATIONS ->
            listOf(SongPartKind.THEME, SongPartKind.ORNAMENTED, SongPartKind.OTHER_MODE, SongPartKind.FULLER, SongPartKind.OUTRO)
        SongForm.KEY_CHANGE -> listOf(
            SongPartKind.INTRO, SongPartKind.THEME, SongPartKind.CONTRAST, SongPartKind.THEME, SongPartKind.CONTRAST,
            SongPartKind.LIFTED_CONTRAST, SongPartKind.OUTRO,
        )
    }

/**
 * 만든 토막 [theme] 을 [form] 으로 펼친 한 곡. 벗어날 때는 [contrasts] 를 앞에 있는 것부터 쓴다. 이미 울리던 화음 뒤에 붙이는
 * 것이면 전주를 두지 않는다.
 */
fun arrange(
    theme: ChordSample.Varied,
    form: SongForm,
    contrasts: List<ContrastFlow>,
    placement: ChordPlacement?,
): ChordSample.Arranged {
    val kinds = form.kinds.filter { it != SongPartKind.INTRO || theme.progression.preceding.isEmpty() }
    val (contrast, episode) = contrasts.map { it.progression }
    val songs = mutableMapOf<SongPartKind, ChordSample.Varied>()
    fun songOf(kind: SongPartKind): ChordSample.Varied = songs.getOrPut(kind) {
        when (kind) {
            SongPartKind.INTRO -> theme.introduction(placement)
            SongPartKind.THEME -> theme
            SongPartKind.CONTRAST -> theme.copy(variation = theme.variation.fuller).over(contrast, placement) { it.higher }
            SongPartKind.EPISODE -> theme.over(episode, placement) { it.sparser }
            SongPartKind.LIFTED_CONTRAST -> songOf(SongPartKind.CONTRAST).lifted()
            SongPartKind.ORNAMENTED -> theme.copy(tune = theme.tune?.ornamented)
            SongPartKind.OTHER_MODE -> theme.inOtherMode()
            SongPartKind.FULLER -> theme.copy(variation = theme.variation.fuller, tune = theme.tune?.copy(ornament = TuneOrnament.RICH))
            SongPartKind.OUTRO -> songOf(kinds[kinds.lastIndex - 1]).ending(theme.variation, placement)
        }
    }
    return ChordSample.Arranged(kinds.map { SongPart(it, songOf(it)) })
}

/** 앞의 네 칸 위에서 가락의 뼈대만 부른다. */
private fun ChordSample.Varied.introduction(placement: ChordPlacement?): ChordSample.Varied {
    val skeleton = singTune(this, placement)?.skeleton.orEmpty().map { it.midi }
    return copy(
        progression = progression.copy(links = progression.links.takeSlots(SLOTS_IN_INTRO)),
        tune = movedTune?.copy(skeleton = skeleton, ornament = TuneOrnament.SKELETON_ONLY),
    )
}

/** 화음을 [progression] 으로 바꾸고, 가락은 [reshape] 대로 앞 가락에 맞추지 않고 새로 부른다. */
private fun ChordSample.Varied.over(
    progression: ChordProgression,
    placement: ChordPlacement?,
    reshape: (Tune) -> Tune,
): ChordSample.Varied {
    val sample = copy(progression = progression)
    return sample.copy(tune = tune?.let { drawTune(sample, placement, reshape(it), after = null) })
}

/** 으뜸화음을 길게 울려 맺는다. 흐름에 풀린 으뜸화음이 있으면 그 색을 따른다. */
private fun ChordSample.Varied.ending(variation: ChordVariation, placement: ChordPlacement?): ChordSample.Varied {
    val home = progression.home
    val chord = (listOf(progression.chords.last()) + progression.chords)
        .firstOrNull { it.root.pitchClass == home.tonic.pitchClass && it.kind.tritoneCount == 0 }
        ?: Chord(home.tonic, if (home.scale.isMajor) ChordKind.MAJOR else ChordKind.MINOR)
    val sample = copy(
        progression = ChordProgression(
            links = listOf(LinkedChord(chord, move = null, halves = SLOTS_IN_OUTRO * HALVES_IN_SLOT)),
            preceding = progression.allChords,
            tonality = home,
        ).withMoves(),
        variation = variation.copy(pattern = ChordPattern.BLOCK, bassLine = null),
    )
    val shape = tune?.copy(contour = TuneContour.FALL, ornament = TuneOrnament.SKELETON_ONLY)
    return sample.copy(tune = shape?.let { drawTune(sample, placement, it, after = singTune(this, placement)?.skeleton?.last()?.midi) })
}

/** 반음 올려 바로 뒤에 잇는다. */
private fun ChordSample.Varied.lifted(): ChordSample.Varied {
    val tonic = PitchName.COMMON[(progression.tonic.pitchClass + 1) % SEMITONES_PER_OCTAVE]
    return copy(progression = progression.movedTo(tonic).after(progression.allChords))
}

private fun ChordSample.Varied.inOtherMode(): ChordSample.Varied {
    val scale = (variation.change as? ScaleChange)?.scale ?: progression.home.scale
    return copy(variation = variation.copy(change = ScaleChange(if (scale.isMajor) Scale.AEOLIAN else Scale.IONIAN)))
}

private val Scale.isMajor: Boolean get() = Interval.MAJOR_THIRD in degrees

/** 빈 음을 채우고 더 촘촘히, 한 단계 세게 친다. 팝의 둘째 악구는 첫 악구보다 반주의 음표가 1.3배쯤 많고 더 세다(POP909 671곡). */
private val ChordVariation.fuller: ChordVariation
    get() = copy(
        voicing = if (voicing == ChordVoicing.SHELL) ChordVoicing.CLOSE else voicing,
        pattern = when (pattern) {
            in STRUCK_PATTERNS -> ChordPattern.PULSE
            in BROKEN_PATTERNS -> ChordPattern.UPWARD
            else -> pattern
        },
        dynamics = ChordDynamics.entries.getOrElse(dynamics.ordinal + 1) { dynamics },
    )

/** 리듬은 그대로 두고 높은 데서 부른다. 팝의 둘째 악구는 첫 악구보다 세 반음쯤 높고 리듬은 셋에 둘이 같다(POP909). */
private val Tune.higher: Tune
    get() = copy(contour = TuneContour.SOAR, isFlipped = !isFlipped)

private val Tune.sparser: Tune
    get() = copy(
        rhythm = if (rhythm == TuneRhythm.LONG) TuneRhythm.SPARSE else TuneRhythm.LONG,
        contour = if (contour == TuneContour.ARCH) TuneContour.RISE else TuneContour.ARCH,
    )

private val Tune.ornamented: Tune
    get() = copy(ornament = if (ornament == TuneOrnament.RICH) TuneOrnament.NORMAL else TuneOrnament.RICH)
