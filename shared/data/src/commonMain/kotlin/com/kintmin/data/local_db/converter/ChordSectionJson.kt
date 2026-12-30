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
import com.kintmin.domain.chord_studio.rule.withMoves
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale
import com.kintmin.musictheory.Tonality
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
private data class ChordSectionJson(
    val links: List<LinkJson>,
    /** 붙일 때 이미 울리고 있던 앞 화음. */
    val preceding: List<ChordJson>,
    val tonality: TonalityJson? = null,
    /** 칸으로 센다. */
    val returns: Set<Int> = emptySet(),
    /** 반 칸으로 센 [returns]. 칸의 가운데에서 돌아가는 것이 있을 때만 있다. */
    val returnHalves: Set<Int>? = null,
    val variation: VariationJson,
    val tune: TuneJson? = null,
    val theme: SongTheme? = null,
    val setting: SettingJson,
    /** `[startTick, chordIndex]` */
    val cues: List<List<Int>>,
    val lengthTick: Int,
    val parts: List<PartJson>,
)

/** 넘어온 길의 이름은 담지 않는다. 화음에서 다시 찾을 수 있는데, 담으면 그 이름을 모르는 옛 앱이 프로젝트를 통째로 읽지 못한다. */
@Serializable
private data class LinkJson(val chord: ChordJson, val halves: Int, val direction: SoundDirection? = null, val stretch: Int = 0)

/** [bass] 는 베이스가 근음이 아닌 음을 짚을 때만 있고, 근음에서 넘어간 글자 이름과 반음의 수를 차례로 담는다. */
@Serializable
private data class ChordJson(val root: PitchNameJson, val kind: ChordKind, val bass: List<Int>? = null)

@Serializable
private data class PitchNameJson(val letter: PitchLetter, val accidental: Int)

@Serializable
private data class TonalityJson(val tonic: PitchNameJson, val scale: Scale)

/** 화음을 바꾸는 방법은 [scale] 과 [substitution] 가운데 하나만 있거나 둘 다 없다. */
@Serializable
private data class VariationJson(
    val scale: Scale? = null,
    val substitution: ChordSubstitution? = null,
    val voicing: ChordVoicing,
    val pattern: ChordPattern,
    val tempo: ChordTempo,
    val dynamics: ChordDynamics,
    val bassLine: ChordBassLine? = null,
)

@Serializable
private data class TuneJson(
    val skeleton: List<Int>,
    val tonicPitchClass: Int,
    val rhythm: TuneRhythm,
    val contour: TuneContour,
    val form: TuneForm,
    val ornament: TuneOrnament,
    val isFlipped: Boolean,
    val formBars: Int,
    val opening: List<OpeningBarJson> = emptyList(),
)

@Serializable
private data class OpeningBarJson(val place: Int, val key: Int, val tones: Set<Int>)

@Serializable
private data class SettingJson(
    val beatsPerBar: Int,
    val holdTick: Int,
    val melodyBottom: Int? = null,
    /** 음표는 [MelodyScoreJson] 과 같은 꼴이다. */
    val melody: List<List<Int>> = emptyList(),
)

@Serializable
private data class PartJson(
    val role: ChordRole,
    val layerIndex: Int? = null,
    val startTick: Int,
    val edits: List<EditedNotesJson> = emptyList(),
)

@Serializable
private data class EditedNotesJson(
    val startTick: Int,
    val endTick: Int,
    val bass: Int,
    val tones: Set<Int>,
    val dynamics: ChordDynamics,
    /** `[startTick, lengthTick, midi, velocity]` */
    val notes: List<List<Int>>,
)

private val chordSectionFormat = Json { ignoreUnknownKeys = true }

internal fun ChordSection.toJson(): JsonElement = chordSectionFormat.encodeToJsonElement(
    ChordSectionJson.serializer(),
    ChordSectionJson(
        links = song.progression.links.map { LinkJson(it.chord.toJson(), it.halves, it.direction, it.stretch) },
        preceding = song.progression.preceding.map { it.toJson() },
        tonality = song.progression.tonality?.let { TonalityJson(it.tonic.toJson(), it.scale) },
        returns = song.progression.returnSlots,
        returnHalves = song.progression.returns.takeIf { halves -> halves.any { it % LinkedChord.HALVES_IN_SLOT != 0 } },
        variation = song.variation.toJson(),
        tune = song.tune?.toJson(),
        theme = song.theme,
        setting = SettingJson(setting.beatsPerBar, setting.holdTick, setting.melodyBottom, setting.melody.toJson()),
        cues = cues.map { listOf(it.startTick, it.chordIndex) },
        lengthTick = lengthTick,
        parts = parts.map { part -> PartJson(part.role, part.layerIndex, part.startTick, part.edits.map { it.toJson() }) },
    ),
)

/** 모르는 이름이 있으면 던진다. */
internal fun JsonElement.toChordSection(): ChordSection {
    val json = chordSectionFormat.decodeFromJsonElement(ChordSectionJson.serializer(), this)
    return ChordSection(
        song = ChordSample.Varied(
            progression = ChordProgression(
                links = json.links.map { LinkedChord(it.chord.toChord(), move = null, it.halves, it.direction, it.stretch) },
                preceding = json.preceding.map { it.toChord() },
                tonality = json.tonality?.let { Tonality(it.tonic.toPitchName(), it.scale) },
                returns = json.returnHalves ?: json.returns.map { it * LinkedChord.HALVES_IN_SLOT }.toSet(),
            ).withMoves(),
            variation = json.variation.toVariation(),
            tune = json.tune?.toTune(),
            theme = json.theme,
        ),
        setting = json.setting.run { ChordSetting(beatsPerBar, holdTick, melodyBottom, melody.toMelodyNotes()) },
        cues = json.cues.map { (startTick, chordIndex) -> ChordCue(startTick, chordIndex) },
        lengthTick = json.lengthTick,
        parts = json.parts.map { part -> ChordPart(part.role, part.layerIndex, part.startTick, part.edits.map { it.toEditedNotes() }) },
    )
}

private fun Chord.toJson() = ChordJson(root.toJson(), kind, bassInterval.takeIf { isSlash }?.let { listOf(it.steps, it.semitones) })

private fun ChordJson.toChord() =
    Chord(root.toPitchName(), kind, bass?.let { (steps, semitones) -> Interval(steps, semitones) } ?: Interval.UNISON)

private fun PitchName.toJson() = PitchNameJson(letter, accidental)

private fun PitchNameJson.toPitchName() = PitchName(letter, accidental)

private fun ChordVariation.toJson(): VariationJson {
    val (scale, substitution) = when (val change = change) {
        is ScaleChange -> change.scale to null
        is ChordSubstitution -> null to change
        null -> null to null
    }
    return VariationJson(scale, substitution, voicing, pattern, tempo, dynamics, bassLine)
}

private fun VariationJson.toVariation() =
    ChordVariation(scale?.let(::ScaleChange) ?: substitution, voicing, pattern, tempo, dynamics, bassLine)

private fun Tune.toJson() = TuneJson(
    skeleton, tonicPitchClass, rhythm, contour, form, ornament, isFlipped, formBars,
    opening = opening.map { OpeningBarJson(it.place, it.key, it.tones) },
)

private fun TuneJson.toTune() = Tune(
    skeleton, tonicPitchClass, rhythm, contour, form, ornament, isFlipped, formBars,
    opening = opening.map { OpeningBar(it.place, it.key, it.tones) },
)

private fun EditedNotes.toJson() = EditedNotesJson(startTick, endTick, bass, tones, dynamics, notes.toJson())

private fun EditedNotesJson.toEditedNotes() = EditedNotes(startTick, endTick, bass, tones, dynamics, notes.toMelodyNotes())
