package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordKind.ADD_9
import com.kintmin.musictheory.ChordKind.AUGMENTED
import com.kintmin.musictheory.ChordKind.DIATONIC_CLUSTER
import com.kintmin.musictheory.ChordKind.DIMINISHED_7
import com.kintmin.musictheory.ChordKind.DOMINANT_13
import com.kintmin.musictheory.ChordKind.DOMINANT_7
import com.kintmin.musictheory.ChordKind.DOMINANT_7_FLAT_9
import com.kintmin.musictheory.ChordKind.DOMINANT_7_SHARP_9
import com.kintmin.musictheory.ChordKind.DOMINANT_9
import com.kintmin.musictheory.ChordKind.DOMINANT_9_SHARP_11
import com.kintmin.musictheory.ChordKind.DOMINANT_9_SUS_4
import com.kintmin.musictheory.ChordKind.HALF_DIMINISHED_7
import com.kintmin.musictheory.ChordKind.MAJOR
import com.kintmin.musictheory.ChordKind.MAJOR_6
import com.kintmin.musictheory.ChordKind.MAJOR_7
import com.kintmin.musictheory.ChordKind.MAJOR_7_SHARP_11
import com.kintmin.musictheory.ChordKind.MAJOR_9
import com.kintmin.musictheory.ChordKind.MINOR
import com.kintmin.musictheory.ChordKind.MINOR_11
import com.kintmin.musictheory.ChordKind.MINOR_6
import com.kintmin.musictheory.ChordKind.MINOR_7
import com.kintmin.musictheory.ChordKind.MINOR_9
import com.kintmin.musictheory.ChordKind.MINOR_ADD_9
import com.kintmin.musictheory.ChordKind.MINOR_MAJOR_7
import com.kintmin.musictheory.ChordKind.MINOR_MAJOR_9
import com.kintmin.musictheory.ChordKind.PENTATONIC_CLUSTER
import com.kintmin.musictheory.ChordKind.SIX_NINE
import com.kintmin.musictheory.ChordKind.SUS_4
import com.kintmin.musictheory.ChordKind.WHOLE_TONE_CLUSTER
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale
import com.kintmin.musictheory.Tonality

private val C = PitchName(PitchLetter.C)
private val C_SHARP = PitchName(PitchLetter.C, accidental = 1)
private val D_FLAT = PitchName(PitchLetter.D, accidental = -1)
private val D = PitchName(PitchLetter.D)
private val E_FLAT = PitchName(PitchLetter.E, accidental = -1)
private val E = PitchName(PitchLetter.E)
private val F = PitchName(PitchLetter.F)
private val F_SHARP = PitchName(PitchLetter.F, accidental = 1)
private val G = PitchName(PitchLetter.G)
private val G_SHARP = PitchName(PitchLetter.G, accidental = 1)
private val A_FLAT = PitchName(PitchLetter.A, accidental = -1)
private val A = PitchName(PitchLetter.A)
private val B_FLAT = PitchName(PitchLetter.B, accidental = -1)
private val B = PitchName(PitchLetter.B)

private val A_MINOR = Tonality(A, Scale.AEOLIAN)
private val G_MAJOR = Tonality(G, Scale.IONIAN)
private val C_MAJOR = Tonality(C, Scale.IONIAN)
private val F_MAJOR = Tonality(F, Scale.IONIAN)
private val C_MINOR = Tonality(C, Scale.AEOLIAN)
private val E_MINOR = Tonality(E, Scale.AEOLIAN)
private val D_MAJOR = Tonality(D, Scale.IONIAN)
private val D_MINOR = Tonality(D, Scale.AEOLIAN)

/** 테마가 정한 대로 [progression] 을 치고 부르는 곡. 붙일 자리에 이미 멜로디가 있으면 부르지 않는다. */
fun SongTheme.songOver(progression: ChordProgression, placement: ChordPlacement?): ChordSample.Varied {
    val sample = ChordSample.Varied(progression, plan.variation, theme = this)
    return if (placement?.hasMelody == true) sample else sample.copy(tune = redrawTune(sample, placement, plan.tune))
}

/** [progression] 이 따르는 이 테마의 흐름. 통째로 옮겼거나 뒤에 더 이은 것도 알아보고, 다른 길로 갔으면 null 이다. */
fun SongTheme.flowOf(progression: ChordProgression): ThemeFlow? = flows.find { flow ->
    val chords = flow.progression.movedTo(progression.tonic).chords
    chords.size <= progression.links.size && chords.zip(progression.chords).all { (one, other) -> one.isEnharmonicWith(other) }
}

/** 테마가 한꺼번에 정하는 것. [tune] 은 뼈대를 그리기 전의 가락이다. */
internal class ThemePlan(val variation: ChordVariation, val tune: Tune)

internal val SongTheme.plan: ThemePlan
    get() = when (this) {
        SongTheme.RAINY_WINDOW -> ThemePlan(
            ChordVariation(change = null, ChordVoicing.OPEN, ChordPattern.UP_AND_DOWN, ChordTempo.SLOW, ChordDynamics.SOFT),
            tuneOf(TuneRhythm.SIGH, TuneContour.FALL, TuneForm.PERIOD),
        )
        SongTheme.FIRST_SNOW -> ThemePlan(
            ChordVariation(change = null, ChordVoicing.WIDE, ChordPattern.UPWARD, ChordTempo.RELAXED, ChordDynamics.SOFT),
            tuneOf(TuneRhythm.TALK, TuneContour.ARCH, TuneForm.AABA),
        )
        SongTheme.SUMMER_FESTIVAL -> ThemePlan(
            ChordVariation(change = null, ChordVoicing.CLOSE, ChordPattern.OFF_BEAT, ChordTempo.FAST, ChordDynamics.NORMAL),
            tuneOf(TuneRhythm.BOUNCE, TuneContour.WAVE, TuneForm.SENTENCE),
        )
        SongTheme.OLD_PHOTO -> ThemePlan(
            ChordVariation(
                voicing = ChordVoicing.SHELL,
                pattern = ChordPattern.WALTZ,
                tempo = ChordTempo.MODERATE,
                dynamics = ChordDynamics.NORMAL,
                bassLine = ChordBassLine.ROOT_AND_FIFTH,
            ),
            tuneOf(TuneRhythm.LONG, TuneContour.ARCH, TuneForm.PERIOD),
        )
        SongTheme.LAST_BATTLE -> ThemePlan(
            ChordVariation(change = null, ChordVoicing.THICK, ChordPattern.TRESILLO, ChordTempo.VERY_FAST, ChordDynamics.NORMAL),
            tuneOf(TuneRhythm.FANFARE, TuneContour.RISE, TuneForm.SENTENCE),
        )
        SongTheme.NIGHT_DRIVE -> ThemePlan(
            ChordVariation(change = null, ChordVoicing.SHELL, ChordPattern.TRESILLO, ChordTempo.RELAXED, ChordDynamics.NORMAL),
            tuneOf(TuneRhythm.PUSH, TuneContour.STAY, TuneForm.AABA),
        )
        SongTheme.UNDERWATER_DREAM -> ThemePlan(
            ChordVariation(change = null, ChordVoicing.FOURTHS, ChordPattern.NOCTURNE, ChordTempo.SLOW, ChordDynamics.SOFT),
            tuneOf(TuneRhythm.SPARSE, TuneContour.WAVE, TuneForm.PERIOD),
        )
        SongTheme.MIDNIGHT_HALLWAY -> ThemePlan(
            ChordVariation(change = null, ChordVoicing.CLUSTER, ChordPattern.PEDAL_POINT, ChordTempo.RELAXED, ChordDynamics.NORMAL),
            tuneOf(TuneRhythm.SNEAK, TuneContour.WAVE, TuneForm.PERIOD),
        )
    }

/** 화음마다 한 마디씩 여덟 마디다. */
val ThemeFlow.progression: ChordProgression
    get() = when (this) {
        ThemeFlow.WET_GLASS -> flowIn(
            A_MINOR,
            A to MINOR_ADD_9, F to MAJOR_7, C to MAJOR, G to MAJOR,
            A to MINOR_7, D to MINOR_7, E to DOMINANT_7, A to MINOR_ADD_9,
        )
        ThemeFlow.STEPPING_DOWN -> flowIn(
            A_MINOR,
            A to MINOR, G to MAJOR, F to MAJOR_7, E to DOMINANT_7,
            A to MINOR, D to MINOR_7, E to DOMINANT_7, A to MINOR,
        )
        ThemeFlow.CIRCLING_LEAVES -> flowIn(
            A_MINOR,
            D to MINOR_7, G to DOMINANT_7, C to MAJOR_7, F to MAJOR_7,
            B to HALF_DIMINISHED_7, E to DOMINANT_7_FLAT_9, A to MINOR_7, A to MINOR_6,
        )
        ThemeFlow.FIRST_FOOTPRINT -> flowIn(
            G_MAJOR,
            G to ADD_9, B to MINOR_7, C to MAJOR_7, D to SUS_4,
            E to MINOR_7, B to MINOR_7, C to ADD_9, G to ADD_9,
        )
        ThemeFlow.WHITE_BREATH -> flowIn(
            G_MAJOR,
            G to MAJOR_7, C to MAJOR_7, G to MAJOR_7, C to MAJOR_9,
            E to MINOR_7, D to MAJOR, C to MAJOR_7, G to ADD_9,
        )
        ThemeFlow.LIKE_A_CANON -> flowIn(
            G_MAJOR,
            G to MAJOR, D to MAJOR, E to MINOR, B to MINOR,
            C to MAJOR, G to MAJOR, C to MAJOR, D to MAJOR,
        )
        ThemeFlow.SINGING_TOGETHER -> flowIn(
            C_MAJOR,
            C to MAJOR, G to MAJOR, A to MINOR, F to MAJOR,
            C to MAJOR, G to MAJOR, F to MAJOR, C to MAJOR,
        )
        ThemeFlow.BEFORE_FIREWORKS -> flowIn(
            C_MAJOR,
            F to MAJOR_7, G to DOMINANT_7, E to MINOR_7, A to MINOR,
            D to MINOR_7, G to DOMINANT_7, C to MAJOR, C to DOMINANT_7,
        )
        ThemeFlow.DRUM_PARADE -> flowIn(
            Tonality(C, Scale.MIXOLYDIAN),
            C to MAJOR, F to MAJOR, B_FLAT to MAJOR, F to MAJOR,
            C to MAJOR, F to MAJOR, G to DOMINANT_7, C to MAJOR,
        )
        ThemeFlow.FADED_SUMMER -> flowIn(
            F_MAJOR,
            B_FLAT to MAJOR_7, B_FLAT to MINOR_6, A to MINOR_7, D to MINOR_7,
            G to MINOR_7, C to DOMINANT_7, F to MAJOR_7, F to MAJOR_6,
        )
        ThemeFlow.NO_WAY_BACK -> flowIn(
            F_MAJOR,
            F to MAJOR_7, A to DOMINANT_7, D to MINOR_7, F to DOMINANT_7,
            B_FLAT to MAJOR_7, B_FLAT to MINOR_6, F to MAJOR_7, C to DOMINANT_7,
        )
        ThemeFlow.OLD_MUSIC_BOX -> flowIn(
            F_MAJOR,
            F to MAJOR, E to HALF_DIMINISHED_7, A to DOMINANT_7, D to MINOR,
            G to MINOR_7, C to DOMINANT_7, F to MAJOR_6, F to MAJOR_6,
        )
        ThemeFlow.LAST_STAND -> flowIn(
            C_MINOR,
            C to MINOR, A_FLAT to MAJOR, B_FLAT to MAJOR, G to MAJOR,
            C to MINOR, A_FLAT to MAJOR, B_FLAT to MAJOR, C to MINOR,
        )
        ThemeFlow.CHARGING -> flowIn(
            C_MINOR,
            C to MINOR, E_FLAT to MAJOR, B_FLAT to MAJOR, F to MAJOR,
            A_FLAT to MAJOR, B_FLAT to MAJOR, C to MINOR, G to DOMINANT_7,
        )
        ThemeFlow.BLACK_GATE -> flowIn(
            Tonality(C, Scale.PHRYGIAN),
            C to MINOR, D_FLAT to MAJOR, C to MINOR, B_FLAT to MAJOR,
            A_FLAT to MAJOR, D_FLAT to MAJOR, G to DOMINANT_7_FLAT_9, C to MINOR,
        )
        ThemeFlow.BETWEEN_SIGNALS -> flowIn(
            Tonality(E, Scale.DORIAN),
            E to MINOR_9, A to DOMINANT_9, E to MINOR_9, A to DOMINANT_13,
            C to MAJOR_9, B to MINOR_7, A to MINOR_9, B to DOMINANT_7_SHARP_9,
        )
        ThemeFlow.RADIO_FOR_TWO -> flowIn(
            E_MINOR,
            C to MAJOR_7, B to DOMINANT_7, E to MINOR_7, G to DOMINANT_9,
            C to MAJOR_7, B to DOMINANT_7, E to MINOR_9, E to MINOR_9,
        )
        ThemeFlow.ACROSS_THE_RIVER -> flowIn(
            E_MINOR,
            A to MINOR_9, D to DOMINANT_13, G to MAJOR_9, C to MAJOR_9,
            A to MINOR_9, A_FLAT to DOMINANT_9_SHARP_11, G to MAJOR_9, G to SIX_NINE,
        )
        ThemeFlow.LIGHT_BELOW -> flowIn(
            Tonality(D, Scale.LYDIAN),
            D to MAJOR_7_SHARP_11, E to MAJOR, D to MAJOR_7_SHARP_11, E to MAJOR,
            B_FLAT to MAJOR_7, C to MAJOR, D to MAJOR_9, D to MAJOR_7_SHARP_11,
        )
        ThemeFlow.SHIFTING_ROOM -> flowIn(
            D_MAJOR,
            D to MAJOR_7, F to MAJOR_7, B_FLAT to MAJOR_7, E_FLAT to MAJOR_7,
            D to MAJOR_7, B_FLAT to MAJOR_7, E_FLAT to MAJOR_7_SHARP_11, D to MAJOR_9,
        )
        ThemeFlow.SPREADING_PAINT -> flowIn(
            D_MAJOR,
            D to WHOLE_TONE_CLUSTER, G to DIATONIC_CLUSTER, B to MINOR_11, G to MAJOR_7_SHARP_11,
            D to PENTATONIC_CLUSTER, B to MINOR_11, A to DOMINANT_9_SUS_4, D to MAJOR_9,
        )
        ThemeFlow.SOUND_BEHIND -> flowIn(
            D_MINOR,
            D to MINOR, B_FLAT to MINOR, D to MINOR, G_SHARP to DIMINISHED_7,
            D to MINOR, B_FLAT to MINOR, E_FLAT to MAJOR, A to DOMINANT_7_FLAT_9,
        )
        ThemeFlow.IN_THE_MIRROR -> flowIn(
            D_MINOR,
            D to MINOR, A_FLAT to MINOR, D to MINOR, A_FLAT to MINOR,
            E_FLAT to MAJOR, D to MINOR, C_SHARP to DIMINISHED_7, D to MINOR_MAJOR_7,
        )
        ThemeFlow.STOPPED_CLOCK -> flowIn(
            D_MINOR,
            D to MINOR_MAJOR_9, F_SHARP to AUGMENTED, B_FLAT to MINOR, A to DOMINANT_7_FLAT_9,
            D to MINOR_MAJOR_7, E_FLAT to MAJOR, C_SHARP to DIMINISHED_7, D to MINOR,
        )
    }

private fun flowIn(tonality: Tonality, vararg chords: Pair<PitchName, ChordKind>) =
    progressionOf(chords.map { (root, kind) -> Chord(root, kind) }, tonality = tonality)

private fun tuneOf(rhythm: TuneRhythm, contour: TuneContour, form: TuneForm) =
    Tune(skeleton = emptyList(), tonicPitchClass = 0, rhythm, contour, form)
