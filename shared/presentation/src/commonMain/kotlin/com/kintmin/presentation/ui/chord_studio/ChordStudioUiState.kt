package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.rule.chords
import com.kintmin.domain.chord_studio.rule.recommendChords
import com.kintmin.domain.chord_studio.rule.recommendNextChords
import com.kintmin.domain.chord_studio.rule.recommendTechniques
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch

data class ChordStudioUiState(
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
) {
    val chords: List<ChordKind> = recommendChords(feeling, style)
    val nextChords: List<LinkedChord> = progression?.let(::recommendNextChords).orEmpty()

    val variation: ChordVariation = chosenVariation ?: ChordVariation(pattern = pattern)
    val varied: ChordSample.Varied? = progression?.let { ChordSample.Varied(it, variation) }
    private val allTechniques: List<ChordTechnique> by lazy { progression?.let(::recommendTechniques).orEmpty() }
    val techniques: List<ChordTechnique> get() = allTechniques.filter { techniqueGroup == null || it.group == techniqueGroup }

    /** 이은 화음 가운데 지금 울리는 자리. 아직 잇지 않은 추천이 울릴 때는 이은 화음 바로 뒤를 가리킨다. */
    val soundingLink: Int?
        get() = sounding?.let { (sample, index) ->
            when (sample) {
                is ChordSample.Linked -> sample.from + index
                is ChordSample.Varied -> index
                is ChordSample.Single, is ChordSample.Connected -> null
            }
        }

    /** 지금 고른 것에서 느낌이나 시대, 장르 하나만 바꾸면 나올 화음 수. */
    fun chordCount(feeling: ChordFeeling? = this.feeling, style: ChordStyle? = this.style): Int =
        recommendChords(feeling, style).size

    fun nextChordCount(style: ChordStyle): Int = nextChords.count { style in it.styles }

    /** 지금 고른 것에서 시대나 장르, 종류 하나만 바꾸면 어울리는 변주 수. */
    fun techniqueCount(style: ChordStyle? = this.style, group: ChordTechniqueGroup? = this.techniqueGroup): Int =
        allTechniques.count { (style == null || style in it.styles) && (group == null || it.group == group) }

    /** 울리지 않을 때, 이은 화음은 넘어간 뒤의 화음을 보인다. */
    fun chordToShow(sample: ChordSample.Plain): List<Pitch> {
        val chords = sample.chords
        val index = sounding?.takeIf { it.sample == sample }?.index
            ?: if (sample is ChordSample.Linked) chords.lastIndex else 0
        return chords[index]
    }

    enum class Stage(val previous: Stage?) {
        CHOOSING(previous = null),
        LINKING(previous = CHOOSING),
        VARYING(previous = LINKING),
    }

    /** [sample] 의 [index] 번째 화음이 울리고 있다. */
    data class Sounding(val sample: ChordSample, val index: Int)
}
