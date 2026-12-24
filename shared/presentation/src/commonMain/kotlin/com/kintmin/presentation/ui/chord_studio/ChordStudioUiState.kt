package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.NextChords
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.rule.arrangedFor
import com.kintmin.domain.chord_studio.rule.bestFor
import com.kintmin.domain.chord_studio.rule.hasMelody
import com.kintmin.domain.chord_studio.rule.leadingFeeling
import com.kintmin.domain.chord_studio.rule.melodyUnder
import com.kintmin.domain.chord_studio.rule.movedInto
import com.kintmin.domain.chord_studio.rule.pitchesIn
import com.kintmin.domain.chord_studio.rule.progressionOf
import com.kintmin.domain.chord_studio.rule.recommendChords
import com.kintmin.domain.chord_studio.rule.recommendNextChords
import com.kintmin.domain.chord_studio.rule.recommendTechniques
import com.kintmin.domain.chord_studio.rule.singTune
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName

data class ChordStudioUiState(
    /** 만들던 곡에서 열었을 때만 있다. */
    val placement: ChordPlacement? = null,
    val stage: Stage = Stage.CHOOSING,
    val feeling: ChordFeeling? = null,
    val style: ChordStyle? = null,
    val pattern: ChordPattern = ChordPattern.BLOCK,
    /** 부드러운 소리는 배음이 적어 화음끼리의 차이가 작게 들린다. */
    val instrument: MelodyInstrument = MelodyInstrument.LEAD,
    val sounding: Sounding? = null,
    val openedSample: ChordSample.Plain? = null,
    /** 이은 화음. 화음을 고르는 자리로 돌아가도 남아 있고, 아직 시작하지 않았으면 null 이다. */
    val progression: ChordProgression? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    /** 아직 변주를 고르지 않았으면 null 이고, 그동안은 [pattern] 으로 친다. */
    val chosenVariation: ChordVariation? = null,
    val techniqueGroup: ChordTechniqueGroup? = null,
    val openedTechnique: ChordTechnique? = null,
    /** 이은 화음에 얹은 멜로디. */
    val tune: Tune? = null,
    /** 들어 보고 고를 멜로디. */
    val tunes: List<Tune> = emptyList(),
    val hasMoreTunes: Boolean = false,
    /** 멜로디에서 뼈대 음을 옮길 마디. */
    val selectedBar: Int = 0,
    val canUndoTune: Boolean = false,
    val canRedoTune: Boolean = false,
    /** 새 프로젝트로 보내려고 이름을 정하는 동안에만 있다. */
    val sending: Sending? = null,
) {
    /** 지금 고르는 화음이 이어질 데. 화음을 고르는 자리에서는 만들던 곡의 앞 화음뿐이고, 그것도 없으면 null 이다. */
    val soFar: ChordProgression? = if (stage == Stage.CHOOSING) {
        placement?.preceding?.takeIf { it.isNotEmpty() }?.let { ChordProgression(links = emptyList(), preceding = it) }
    } else {
        progression
    }

    /** 지금 고르는 화음과 함께 울릴 멜로디. 만들던 곡이 없거나 비어 있으면 null 이다. */
    val melody: HeardMelody? by lazy { placement?.melodyUnder(index = soFar?.links?.size ?: 0, pattern) }

    val chords: List<Chord> by lazy { recommendChords(feeling, style).map(::chordOf) }

    /** 한 소절로 들려줄 시대나 장르. 느낌까지 고르면 그 느낌의 소절이 아니라서 없다. */
    val exampleStyle: ChordStyle? get() = style.takeIf { feeling == null }

    /** 이을 때 따르는 느낌. 고른 것이 없으면 첫 화음의 느낌을 잇는다. */
    val linkingFeeling: ChordFeeling? = feeling ?: soFar?.leadingFeeling.takeIf { style == null }
    private val allNextChords: List<LinkedChord> by lazy { soFar?.let { recommendNextChords(it, melody) }.orEmpty() }
    val nextChords: NextChords by lazy { allNextChords.arrangedFor(linkingFeeling, style, melody) }

    /** 아직 들은 것이 없을 때 리듬이나 소리를 바꾸면 들려줄 것. */
    val firstSample: ChordSample?
        get() = if (soFar == null) {
            chords.firstOrNull()?.let(ChordSample::Single)
        } else {
            (nextChords.matching + nextChords.others).firstOrNull()?.let { (soFar + it).sampleAt(soFar.links.size) }
        }

    /** 붙일 자리에 이미 멜로디가 있으면 새로 얹지 않는다. */
    val canAddTune: Boolean = placement?.hasMelody != true
    val variation: ChordVariation = chosenVariation ?: ChordVariation(pattern = pattern)
    val varied: ChordSample.Varied? = progression?.let { ChordSample.Varied(it, variation, tune.takeIf { canAddTune }) }

    /** 멜로디를 권할 때 따르는 느낌. 시대나 장르를 골랐어도 첫 화음의 느낌을 잇는다. */
    val tuneFeeling: ChordFeeling? get() = feeling ?: progression?.leadingFeeling
    val sung: SungTune? by lazy { varied?.let { singTune(it, placement) } }
    private val allTechniques: List<ChordTechnique> by lazy {
        progression?.let { recommendTechniques(it, placement) }.orEmpty()
    }
    val techniques: List<ChordTechnique> get() = allTechniques.filter { techniqueGroup == null || it.group == techniqueGroup }

    /** 이은 화음 가운데 지금 울리는 자리. 아직 잇지 않은 추천이 울릴 때는 이은 화음 바로 뒤를 가리킨다. */
    val soundingLink: Int?
        get() = sounding?.let { (sample, index) ->
            when (sample) {
                is ChordSample.Linked -> index?.let { sample.from + it }
                is ChordSample.Varied -> index
                is ChordSample.Single, is ChordSample.Connected -> null
            }
        }

    /** 종류마다 들려줄 화음. 함께 울릴 멜로디에 가장 어울리는 음에서 시작하고, 멜로디가 없으면 도에서 시작한다. */
    fun chordOf(kind: ChordKind): Chord = melody?.let(kind::bestFor) ?: Chord(PitchName(PitchLetter.C), kind)

    /** 도에서 시작하는 [example] 을 만들던 곡의 조로 옮겨 앞 화음에 이은 것. 함께 울릴 멜로디가 없으면 그대로다. */
    fun inSong(example: ChordProgression): ChordProgression =
        melody?.let { progressionOf(example.movedInto(it).chords, placement?.preceding.orEmpty()) } ?: example

    /** 지금 고른 것에서 느낌이나 시대, 장르 하나만 바꾸면 나올 화음 수. */
    fun chordCount(feeling: ChordFeeling? = this.feeling, style: ChordStyle? = this.style): Int =
        if (soFar == null) recommendChords(feeling, style).size else allNextChords.arrangedFor(feeling, style).matching.size

    /** 지금 고른 것에서 시대나 장르, 종류 하나만 바꾸면 어울리는 변주 수. */
    fun techniqueCount(style: ChordStyle? = this.style, group: ChordTechniqueGroup? = this.techniqueGroup): Int =
        allTechniques.count { (style == null || style in it.styles) && (group == null || it.group == group) }

    /** 울리지 않을 때, 이은 화음은 넘어간 뒤의 화음을 보인다. */
    fun chordToShow(sample: ChordSample.Plain): List<Pitch> {
        val chords = sample.pitchesIn(placement)
        val index = sounding?.takeIf { it.sample == sample }?.index
            ?: if (sample is ChordSample.Linked) chords.lastIndex else 0
        return chords[index]
    }

    enum class Stage(val previous: Stage?) {
        CHOOSING(previous = null),
        LINKING(previous = CHOOSING),
        VARYING(previous = LINKING),
        CHOOSING_TUNE(previous = VARYING),
        EDITING_TUNE(previous = CHOOSING_TUNE),
    }

    /** [initialName] 은 이름 칸에 미리 채워 둘 이름이다. */
    data class Sending(val sample: ChordSample, val initialName: String)

    /**
     * [sample] 의 [index] 번째 화음이 울리고 있다. 만들던 곡의 앞 마디부터 들려주는 동안에는 null 이다. [bar] 는 얹은 멜로디의 몇째
     * 마디인지다.
     */
    data class Sounding(val sample: ChordSample, val index: Int?, val bar: Int? = null)
}
