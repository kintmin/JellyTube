package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlin.random.Random

/**
 * 변주는 거기 든 방식으로, 나머지는 [pattern] 으로 친다. 첫 레이어는 [instrument] 가, 둘째는 베이스가 친다. [random] 은 우연에
 * 맡기는 방식만 쓴다. [placement] 에 붙일 것이면 그 곡의 박자로 치고, 그대로 치는 화음은 한 마디씩 울린다.
 */
fun performChords(
    sample: ChordSample,
    pattern: ChordPattern,
    instrument: MelodyInstrument,
    random: Random = Random,
    placement: ChordPlacement? = null,
): ChordPerformance {
    val variation = (sample as? ChordSample.Varied)?.variation ?: ChordVariation(pattern = pattern)
    val original = voicedProgressionOf(sample, placement, random)
    val phrase = (variation.change?.let(original::changedBy) ?: original).play(variation.pattern)
    val upper = MelodyNoteLayer(instrument, phrase.upper, volume = instrument.chordVolume)
    val layers = if (sample.isShape && placement == null) {
        listOf(upper.copy(notes = phrase.upper + phrase.bass))
    } else {
        listOf(upper, MelodyNoteLayer(MelodyInstrument.BASS, phrase.bass, volume = BASS_VOLUME)).filter { it.hasSound }
    }
    val score = MelodyScore(
        bpm = variation.tempo.bpm,
        beatsPerBar = variation.pattern.beatsPerBar ?: original.beatsPerBar,
        layers = layers,
    )
    return ChordPerformance(score, phrase.cues)
}

/**
 * 여러 음이 함께 울리므로 멜로디보다 줄인다. 베이스와 합친 크기가 치는 방식들의 가운데에서 멜로디 한 줄보다 1~2dB 작도록
 * K 가중(ITU-R BS.1770)으로 쟀다. 아르페지오는 음이 금세 잦아들어 줄이지 않는다.
 */
private val MelodyInstrument.chordVolume: Float get() = if (this == MelodyInstrument.ARPEGGIO) 1f else 0.5f
private const val BASS_VOLUME = 0.8f

/** 화음 하나나 잇는 방법의 예를 정해진 모양대로 들려주는 것. 베이스를 떼면 그 모양이 들리지 않는다. */
private val ChordSample.isShape: Boolean get() = this is ChordSample.Single || this is ChordSample.Connected

private fun VoicedProgression.play(pattern: ChordPattern): Phrase = when (pattern) {
    ChordPattern.BLOCK -> block()
    ChordPattern.UPWARD -> upward()
    ChordPattern.DOWNWARD -> downward()
    ChordPattern.UP_AND_DOWN -> upAndDown()
    ChordPattern.ALBERTI_BASS -> albertiBass()
    ChordPattern.PRELUDE -> prelude()
    ChordPattern.NOCTURNE -> nocturne()
    ChordPattern.PULSE -> pulse()
    ChordPattern.INVERSIONS -> inversions()
    ChordPattern.PEDAL_POINT -> pedalPoint()
    ChordPattern.CANON -> canon()
    ChordPattern.CONTRARY_MOTION -> contraryMotion()
    ChordPattern.CHIP_ARPEGGIO -> chipArpeggio()
    ChordPattern.PASSING_TONES -> passingTones()
    ChordPattern.NEIGHBOR_TONES -> neighborTones()
    ChordPattern.TRILL -> trill()
    ChordPattern.OMITTED_THIRD -> omittedThird()
    ChordPattern.ADDITIVE_PROCESS -> additiveProcess()
    ChordPattern.SUBTRACTIVE_PROCESS -> subtractiveProcess()
    ChordPattern.RETROGRADE -> retrograde()
    ChordPattern.MELODIC_INVERSION -> melodicInversion()
    ChordPattern.AUGMENTATION -> augmentation()
    ChordPattern.DIMINUTION -> diminution()
    ChordPattern.FRAGMENTATION -> fragmentation()
    ChordPattern.SEQUENCE -> sequence()
    ChordPattern.CHACONNE -> chaconne()
    ChordPattern.SYNCOPATION -> syncopation()
    ChordPattern.SWING -> swing()
    ChordPattern.TRESILLO -> tresillo()
    ChordPattern.COMPOUND_METER -> compoundMeter()
    ChordPattern.HEMIOLA -> hemiola()
    ChordPattern.THREE_AGAINST_TWO -> threeAgainstTwo()
    ChordPattern.POLYMETER -> polymeter()
    ChordPattern.SEVEN_EIGHT -> sevenEight()
    ChordPattern.DISPLACEMENT -> displacement()
    ChordPattern.FRENCH_OVERTURE -> frenchOverture()
    ChordPattern.WALTZ -> waltz()
    ChordPattern.MAZURKA -> mazurka()
    ChordPattern.MINUET -> minuet()
    ChordPattern.POLONAISE -> polonaise()
    ChordPattern.HABANERA -> habanera()
    ChordPattern.OSTINATO -> ostinato()
    ChordPattern.PHASE -> phase()
    ChordPattern.TWELVE_TONE_ROW -> twelveToneRow()
    ChordPattern.TOTAL_SERIALISM -> totalSerialism()
    ChordPattern.ALEATORIC -> aleatoric()
    ChordPattern.STOCHASTIC -> stochastic()
    ChordPattern.CELLULAR_AUTOMATON -> cellularAutomaton()
    ChordPattern.AMBIENT -> ambient()
    ChordPattern.HARMONIC_SERIES -> harmonicSeries()
    ChordPattern.TINTINNABULI -> tintinnabuli()
}
