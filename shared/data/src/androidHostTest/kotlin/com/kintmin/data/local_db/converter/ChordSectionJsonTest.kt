package com.kintmin.data.local_db.converter

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.domain.chord_studio.model.ChordCue
import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordPart
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.ChordSetting
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.EditedNotes
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.OpeningBar
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.domain.chord_studio.rule.progressionOf
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordMove
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale
import com.kintmin.musictheory.Tonality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordSectionJsonTest {

    /** 담을 수 있는 것을 모두 담은 흐름. */
    private val full = ChordSection(
        song = ChordSample.Varied(
            progression = ChordProgression(
                links = listOf(
                    LinkedChord(
                        Chord(PitchName(PitchLetter.F, accidental = 1), ChordKind.MINOR_9, bassInterval = Interval.MINOR_THIRD),
                        move = null,
                        halves = 3,
                    ),
                    LinkedChord(Chord(PitchName(PitchLetter.B), ChordKind.DOMINANT_13), move = null, halves = 1),
                ),
                preceding = listOf(Chord(PitchName(PitchLetter.E, accidental = -1), ChordKind.QUARTAL)),
                tonality = Tonality(PitchName(PitchLetter.E), Scale.DORIAN),
                returns = setOf(2),
            ),
            variation = ChordVariation(
                change = ScaleChange(Scale.WHOLE_TONE),
                voicing = ChordVoicing.SHELL,
                pattern = ChordPattern.TRESILLO,
                tempo = ChordTempo.RELAXED,
                dynamics = ChordDynamics.SOFT,
                bassLine = ChordBassLine.WALKING,
            ),
            tune = Tune(
                skeleton = listOf(76, 74),
                tonicPitchClass = 4,
                rhythm = TuneRhythm.PUSH,
                contour = TuneContour.STAY,
                form = TuneForm.AABA,
                ornament = TuneOrnament.RICH,
                isFlipped = true,
                formBars = 1,
                opening = listOf(OpeningBar(place = 0, key = 79, tones = setOf(4, 7, 11))),
            ),
            theme = SongTheme.NIGHT_DRIVE,
        ),
        setting = ChordSetting(
            beatsPerBar = 4,
            holdTick = 1920,
            melodyBottom = 64,
            melody = listOf(MelodyNote(startTick = 240, lengthTick = 960, midi = 71, velocity = 90)),
        ),
        cues = listOf(ChordCue(0, 0), ChordCue(2880, 1)),
        lengthTick = 3840,
        parts = listOf(
            ChordPart(
                role = ChordRole.CHORDS,
                layerIndex = 1,
                startTick = 1920,
                edits = listOf(
                    EditedNotes(
                        startTick = 0,
                        endTick = 2880,
                        bass = 42,
                        tones = setOf(6, 9, 1, 4, 8),
                        dynamics = ChordDynamics.LOUD,
                        notes = listOf(MelodyNote(startTick = 480, lengthTick = 240, midi = 66, velocity = 53)),
                    ),
                    EditedNotes(2880, 3840, bass = 47, tones = setOf(11), dynamics = ChordDynamics.SOFT, notes = emptyList()),
                ),
            ),
            ChordPart(ChordRole.BASS, layerIndex = null, startTick = 1920),
            ChordPart(ChordRole.TUNE, layerIndex = 0, startTick = 2400),
        ),
    )

    /** 빠질 수 있는 것이 모두 빠진 흐름. */
    private val plain = ChordSection(
        song = ChordSample.Varied(ChordProgression(ChordKind.MAJOR), ChordVariation(ChordSubstitution.PLANING)),
        setting = ChordSetting(beatsPerBar = 3, holdTick = 1440, melodyBottom = null),
        cues = listOf(ChordCue(0, 0)),
        lengthTick = 1440,
        parts = listOf(ChordPart(ChordRole.CHORDS, layerIndex = 0, startTick = 0)),
    )

    @Test
    fun `곡에 붙인 화음의 흐름을 그대로 되읽는다`() {
        val changed = full.song.progression.run { copy(links = links.map { it.copy(direction = SoundDirection.UP, stretch = -1) }, returns = setOf(2, 3)) }
        val sections = listOf(full, plain, plain.copy(song = plain.song.copy(variation = ChordVariation(), progression = changed)))
        val score = MelodyScore(layers = List(2) { MelodyNoteLayer(MelodyInstrument.LEAD) }, chordSections = sections)

        assertEquals(score, MelodyScoreJson.decode(MelodyScoreJson.encode(score)))
    }

    /** 2.3.0 은 돌아가는 자리를 칸으로 읽는다. */
    @Test
    fun `칸의 가운데에서 돌아가면 옛 앱이 읽을 칸을 함께 적는다`() {
        val returning = plain.copy(song = plain.song.copy(progression = plain.song.progression.copy(returns = setOf(3))))

        val encoded = MelodyScoreJson.encode(MelodyScore(layers = emptyList(), chordSections = listOf(returning)))

        assertTrue(encoded, "\"returns\":[2]" in encoded)
    }

    @Test
    fun `이어 온 길의 이름은 저장하지 않고 읽을 때 화음에서 다시 찾는다`() {
        val progression = progressionOf(
            listOf(PitchLetter.D to ChordKind.MINOR_7, PitchLetter.G to ChordKind.DOMINANT_7).map { (root, kind) -> Chord(PitchName(root), kind) },
        )
        val score = MelodyScore(layers = emptyList(), chordSections = listOf(plain.copy(song = plain.song.copy(progression = progression))))

        val encoded = MelodyScoreJson.encode(score)

        assertEquals(ChordMove.TWO_FIVE, progression.links.last().move)
        assertFalse(ChordMove.entries.any { "\"${it.name}\"" in encoded })
        assertEquals(score, MelodyScoreJson.decode(encoded))
    }

    private fun stored(theme: String) = """{"version":2,"bpm":120,"layers":[],"chords":[{
        "links":[
            {"chord":{"root":{"letter":"F","accidental":1},"kind":"MINOR_9","bass":[2,3]},"halves":3},
            {"chord":{"root":{"letter":"B","accidental":0},"kind":"DOMINANT_13"},"move":"MINOR_TWO_FIVE","halves":1}],
        "preceding":[{"root":{"letter":"E","accidental":-1},"kind":"QUARTAL"}],
        "tonality":{"tonic":{"letter":"E","accidental":0},"scale":"DORIAN"},
        "returns":[1],
        "variation":{"scale":"WHOLE_TONE","voicing":"SHELL","pattern":"TRESILLO","tempo":"RELAXED","dynamics":"SOFT","bassLine":"WALKING"},
        "tune":{"skeleton":[76,74],"tonicPitchClass":4,"rhythm":"PUSH","contour":"STAY","form":"AABA","ornament":"RICH",
            "isFlipped":true,"formBars":1,"opening":[{"place":0,"key":79,"tones":[4,7,11]}]},
        "theme":"$theme",
        "setting":{"beatsPerBar":4,"holdTick":1920,"melodyBottom":64,"melody":[[240,960,71,90]]},
        "cues":[[0,0],[2880,1]],
        "lengthTick":3840,
        "parts":[
            {"role":"CHORDS","layerIndex":1,"startTick":1920,"edits":[
                {"startTick":0,"endTick":2880,"bass":42,"tones":[6,9,1,4,8],"dynamics":"LOUD","notes":[[480,240,66,53]]},
                {"startTick":2880,"endTick":3840,"bass":47,"tones":[11],"dynamics":"SOFT","notes":[]}]},
            {"role":"BASS","startTick":1920},
            {"role":"TUNE","layerIndex":0,"startTick":2400}]}]}"""

    @Test
    fun `이미 저장된 흐름을 읽는다`() {
        assertEquals(listOf(full), MelodyScoreJson.decode(stored(theme = "NIGHT_DRIVE"))?.chordSections)
    }

    @Test
    fun `모르는 테마가 있으면 테마만 빼고 읽지 않고 실패한다`() {
        assertNull(MelodyScoreJson.decode(stored(theme = "MOONLIGHT")))
    }

    @Test
    fun `저장해 온 이름은 하나도 사라지지 않는다`() = mapOf(
        ChordKind.entries to """
            MAJOR MINOR DIMINISHED AUGMENTED ADD_9 MINOR_ADD_9 ADD_11 MAJOR_6 MINOR_6 SIX_NINE MAJOR_7 MINOR_7 DOMINANT_7 MINOR_MAJOR_7
            HALF_DIMINISHED_7 DIMINISHED_7 MAJOR_9 MINOR_9 DOMINANT_9 MINOR_MAJOR_9 DOMINANT_7_FLAT_9 DOMINANT_7_SHARP_9 MINOR_11
            MAJOR_7_SHARP_11 DOMINANT_9_SHARP_11 DOMINANT_13 DOMINANT_7_FLAT_13 SUS_4 SUS_2 DOMINANT_7_SUS_4 DOMINANT_9_SUS_4
            QUARTAL SO_WHAT QUINTAL POWER TRITONE_POWER WHOLE_TONE_CLUSTER PENTATONIC_CLUSTER DIATONIC_CLUSTER SPREAD_CLUSTER
            SEMITONE_CLUSTER EIGHT_NOTE_CLUSTER CHAOS POLYCHORD PETRUSHKA ELEKTRA AUGURS BRIDGE WHOLE_TONE WHOLE_TONE_ALL TRISTAN
            MYSTIC FARBEN VIENNESE_TRICHORD DREAM OVERTONE""",
        PitchLetter.entries to "C D E F G A B",
        Scale.entries to """
            IONIAN DORIAN PHRYGIAN LYDIAN MIXOLYDIAN AEOLIAN LOCRIAN HARMONIC_MINOR MELODIC_MINOR PENTATONIC BLUES WHOLE_TONE OCTATONIC""",
        ChordSubstitution.entries to """
            SECONDARY_DOMINANT TRITONE_SUBSTITUTE REHARMONIZATION EXTENSION CHROMATIC_SLIDE PLANING QUARTAL QUINTAL CLUSTER POLYTONAL
            ATONAL""",
        ChordVoicing.entries to "CLOSE OPEN SHELL WIDE THICK FOURTHS CLUSTER",
        ChordBassLine.entries to "ROOT_AND_FIFTH TENTHS WALKING",
        ChordPattern.entries to """
            BLOCK UPWARD DOWNWARD UP_AND_DOWN ALBERTI_BASS PRELUDE NOCTURNE PULSE INVERSIONS PEDAL_POINT CANON CONTRARY_MOTION
            CHIP_ARPEGGIO PASSING_TONES NEIGHBOR_TONES TRILL OMITTED_THIRD ADDITIVE_PROCESS SUBTRACTIVE_PROCESS RETROGRADE
            MELODIC_INVERSION AUGMENTATION DIMINUTION FRAGMENTATION SEQUENCE CHACONNE CALL_AND_RESPONSE OFF_BEAT ANTICIPATION SWING
            CHARLESTON TRESILLO COMPOUND_METER HEMIOLA THREE_AGAINST_TWO FOUR_AGAINST_THREE POLYMETER
            FIVE_FOUR SEVEN_EIGHT DISPLACEMENT FRENCH_OVERTURE WALTZ MAZURKA MINUET POLONAISE HABANERA
            OSTINATO PHASE
            TWELVE_TONE_ROW TOTAL_SERIALISM ALEATORIC STOCHASTIC CELLULAR_AUTOMATON AMBIENT HARMONIC_SERIES QUARTER_TONES
            TINTINNABULI""",
        ChordTempo.entries to "SLOW RELAXED MODERATE FAST VERY_FAST",
        SoundDirection.entries to "UP DOWN",
        ChordDynamics.entries to "SOFT NORMAL LOUD",
        TuneRhythm.entries to "LONG SIGH TALK BOUNCE PUSH RUN FANFARE SPARSE SNEAK DOTTED",
        TuneContour.entries to "ARCH FALL RISE WAVE STAY SOAR",
        TuneForm.entries to "PERIOD SENTENCE AABA",
        TuneOrnament.entries to "SKELETON_ONLY NORMAL RICH",
        SongTheme.entries to """
            RAINY_WINDOW FIRST_SNOW SUMMER_FESTIVAL OLD_PHOTO LAST_BATTLE NIGHT_DRIVE UNDERWATER_DREAM MIDNIGHT_HALLWAY""",
        ChordRole.entries to "CHORDS BASS TUNE",
        MelodyInstrument.entries to "LEAD SOFT_LEAD PURE_LEAD PIANO ARPEGGIO BASS BASS_GUITAR DRUMS ACOUSTIC_DRUMS",
    ).forEach { (entries, saved) ->
        assertEquals(emptyList<String>(), saved.split(Regex("\\s+")).filter { it.isNotEmpty() } - entries.map { it.name }.toSet())
    }
}
