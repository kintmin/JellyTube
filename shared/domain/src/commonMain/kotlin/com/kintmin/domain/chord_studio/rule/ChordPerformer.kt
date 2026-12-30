package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordCue
import com.kintmin.domain.chord_studio.model.ChordPart
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.SongPart
import com.kintmin.domain.chord_studio.model.SongPartKind
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 변주는 거기 든 방식으로, 나머지는 [pattern] 으로 친다. 첫 레이어는 [instrument] 가, 그다음은 베이스와 얹은 가락이 저마다 친다.
 * [random] 은 우연에 맡기는 방식만 쓴다. [placement] 에 붙일 것이면 그 곡의 박자로 치고, 그대로 치는 화음은 한 마디씩 울린다. 잇는
 * 방법의 예는 화음의 이름이 없어 흐름을 담지 않는다.
 */
fun performChords(
    sample: ChordSample,
    pattern: ChordPattern,
    instrument: MelodyInstrument,
    random: Random = Random,
    placement: ChordPlacement? = null,
): ChordPerformance = when (sample) {
    is ChordSample.Passage -> performPassage(sample, pattern, instrument, random, placement)
    is ChordSample.Arranged -> performParts(sample.parts, pattern, instrument, random, placement)
}

/** 구간마다 따로 쳐서 마디에 맞춰 차례로 잇는다. 이렇게 친 것의 [ChordPerformance.cues] 는 화음이 아니라 구간마다 하나다. */
private fun performParts(
    parts: List<SongPart>,
    pattern: ChordPattern,
    instrument: MelodyInstrument,
    random: Random,
    placement: ChordPlacement?,
): ChordPerformance {
    val place = placement.inMeterOf(parts.first().song.variation.pattern)
    // 다시 나온 구간을 새로 치면 우연에 맡기는 방식은 달라진다.
    val played = parts.distinct().associateWith { part ->
        // 다시 연 화음에서 손으로 고친 음표는 만든 토막의 것이다.
        val own = if (part.kind == SongPartKind.THEME) place else place?.copy(section = null, edits = emptyMap())
        performPassage(part.song, pattern, instrument, random, own)
    }
    val performances = parts.map(played::getValue)
    val sections = performances.map { it.score.chordSections.single() }
    val bar = performances.first().score.ticksPerBar
    val starts = sections.runningFold(0) { start, section -> start + (section.lengthTick + bar - 1) / bar * bar }
    val roles = sections.flatMap { it.parts }.map { it.role }.distinct().sorted()
    val layers = roles.map { role ->
        val layers = performances.zip(sections) { performance, section -> section.layerIndexOf(role)?.let(performance.score.layers::get) }
        val notes = layers.zip(starts) { layer, start ->
            (layer as? MelodyNoteLayer)?.notes.orEmpty().map { it.copy(startTick = it.startTick + start) }
        }
        layers.firstNotNullOf { it as? MelodyNoteLayer }.copy(notes = notes.flatten())
    }
    return ChordPerformance(
        score = performances.first().score.copy(
            layers = layers,
            chordSections = sections.zip(starts) { section, start ->
                section.copy(parts = section.parts.map { it.copy(layerIndex = roles.indexOf(it.role), startTick = start) })
            },
        ),
        cues = parts.indices.map { ChordCue(starts[it], chordIndex = it) },
    )
}

/** 제 박자가 있는 [pattern] 으로 시작하면, 뒤에 이을 것까지 그 박자로 치게 한다. */
private fun ChordPlacement?.inMeterOf(pattern: ChordPattern): ChordPlacement? {
    val beatsPerBar = pattern.beatsPerBar ?: return this
    val placement = this ?: ChordPlacement(MelodyScore(), layerIndex = null, startTick = 0)
    return placement.copy(score = placement.score.copy(beatsPerBar = beatsPerBar))
}

private fun performPassage(
    sample: ChordSample.Passage,
    pattern: ChordPattern,
    instrument: MelodyInstrument,
    random: Random,
    placement: ChordPlacement?,
): ChordPerformance {
    val variation = (sample as? ChordSample.Varied)?.variation ?: ChordVariation(pattern = pattern)
    val tune = (sample as? ChordSample.Varied)?.movedTune
    val played = voicedProgressionOf(sample, placement, random, pattern = variation.pattern).playedBy(variation)
    val phrase = played.phrase
    val edits = (sample as? ChordSample.Varied)?.let { placement?.editsKeptIn(it, played) }.orEmpty()
    val tuneInstrument = tune?.let { placement?.tuneLayer?.instrument ?: instrument.singer }
    // 있던 레이어에서 이어 부르는 가락은 소리를 바꿀 수 없어, 같은 소리면 화음이 비킨다. 피아노 가락은 화음이 비켜도 더 또렷해지지
    // 않아 함께 피아노로 친다.
    val yields = tuneInstrument == instrument && instrument != MelodyInstrument.PIANO
    val chordInstrument = if (yields) instrument.partner else instrument
    val upper = MelodyNoteLayer(chordInstrument, played.notesOf(ChordRole.CHORDS, tune), volume = chordInstrument.chordVolume)
    val parts = if (sample.isShape && placement == null) {
        listOf(ChordRole.CHORDS to upper.copy(notes = upper.notes + played.notesOf(ChordRole.BASS, tune)))
    } else {
        listOfNotNull(
            ChordRole.CHORDS to upper,
            ChordRole.BASS to MelodyNoteLayer(
                placement?.bassInstrument ?: instrument.bass,
                played.notesOf(ChordRole.BASS, tune),
                volume = BASS_VOLUME,
            ),
            tuneInstrument?.let { ChordRole.TUNE to MelodyNoteLayer(it, played.notesOf(ChordRole.TUNE, tune)) },
        ).map { (role, layer) -> role to layer.copy(notes = EditedNotesMover(played, role).replaceIn(layer.notes, edits[role].orEmpty())) }
            // 손으로 지워 조용한 부분을 빼면, 나중에 화음을 이을 때 지운 데까지 새로 친다.
            .filter { (role, layer) -> layer.hasSound || !edits[role].isNullOrEmpty() }
    }
    val section = sample.songWith(variation)?.let { song ->
        ChordSection(
            song = song,
            setting = played.progression.setting.run { copy(melody = melody.filter { it.startTick < phrase.endTick }) },
            cues = phrase.cues,
            lengthTick = phrase.endTick,
            parts = parts.mapIndexed { index, (role, _) -> ChordPart(role, layerIndex = index, startTick = 0, edits[role].orEmpty()) },
        )
    }
    val score = MelodyScore(
        bpm = variation.tempo.bpm,
        beatsPerBar = played.beatsPerBar,
        layers = parts.map { (_, layer) -> layer },
        chordSections = listOfNotNull(section),
    )
    return ChordPerformance(score, phrase.cues)
}

private fun ChordSample.Passage.songWith(variation: ChordVariation): ChordSample.Varied? = when (this) {
    is ChordSample.Varied -> this
    is ChordSample.Linked -> ChordSample.Varied(progression, variation)
    is ChordSample.Single -> ChordSample.Varied(ChordProgression(chord), variation)
    is ChordSample.Connected -> null
}

/** 바꿀 것을 바꾸고 친 화음. 가락은 [sungOver] 위에서 부른다. 가락은 두고 화음만 바꾼 것이면 바꾸기 전에 친 것이다. */
internal class PlayedChords(
    val progression: VoicedProgression,
    val phrase: Phrase,
    val variation: ChordVariation,
    private val sungOver: Phrase = phrase,
) {

    private val pattern: ChordPattern get() = variation.pattern

    val beatsPerBar: Int get() = pattern.beatsPerBar ?: progression.beatsPerBar

    val tuneBars: List<TuneBar> by lazy { sungOver.tuneBars(MelodyScore.ticksPerBarOf(beatsPerBar)) }

    fun sing(tune: Tune): SungTune = progression.sing(tune, tuneBars, isSwung = pattern in SWUNG_PATTERNS)

    /** 함께 울리는 멜로디. 얹은 가락이 없으면 만들던 곡의 것이다. */
    val melody: List<MelodyNote> by lazy { progression.tune?.let(::sing)?.notes ?: progression.setting.melody }

    /** 화음마다 함께 울리는 멜로디의 음과 그 길이. */
    fun melodyTones(): Map<ChordSource, Map<Int, Int>> {
        val ends = phrase.chords.drop(1).map { it.startTick } + phrase.endTick
        return phrase.chords.zip(ends)
            .groupBy({ (cue, _) -> cue.chord.source }, { (cue, end) -> cue.startTick until end })
            .mapValues { (_, ticks) -> melody.toneTicksIn(ticks) }
    }

    /** [role] 이 치는 음표. [tune] 은 얹은 가락이다. */
    fun notesOf(role: ChordRole, tune: Tune?): List<MelodyNote> = when (role) {
        ChordRole.CHORDS -> phrase.upper
        ChordRole.BASS -> phrase.bass
        ChordRole.TUNE -> tune?.let(::sing)?.notes.orEmpty()
    }.struck(variation.dynamics.velocityScale)
}

internal fun VoicedProgression.playedBy(variation: ChordVariation): PlayedChords {
    val hearsMelody = variation.change == ChordSubstitution.REHARMONIZATION
    val before = if (hearsMelody) PlayedChords(this, phraseIn(variation), variation) else null
    val changed = before?.let { withChords(reharmonized(it.melodyTones())) } ?: variation.change?.let(::changedBy) ?: this
    val phrase = changed.phraseIn(variation)
    val sungOver = before?.phrase ?: phrase
    val played = PlayedChords(changed, phrase, variation, sungOver)
    if (variation.pattern != ChordPattern.CALL_AND_RESPONSE) return played
    return PlayedChords(changed, played.answering(), variation, sungOver)
}

private fun VoicedProgression.phraseIn(variation: ChordVariation): Phrase {
    val pattern = variation.pattern
    val phrase = when (pattern) {
        in SERIAL_PATTERNS -> play(pattern)
        ChordPattern.BLOCK -> playSharing { play(pattern) }.let { if (isBySlot) it else it.sustained() }
        else -> playSharing { play(pattern) }
    }
    val line = variation.bassLine?.takeIf { pattern.hasBass } ?: return phrase
    return withBass(phrase, line, pattern.beatsPerBar ?: beatsPerBar)
}

/** 한 박을 셋으로 나눠, 가락도 거기 맞춰 흔들어 부르는 방식. */
private val SWUNG_PATTERNS = setOf(ChordPattern.SWING, ChordPattern.CHARLESTON, ChordPattern.COMPOUND_METER)

/** 모든 화음의 음을 한 줄로 세워 치므로 화음마다의 칸이 없다. */
private val SERIAL_PATTERNS = setOf(ChordPattern.TWELVE_TONE_ROW, ChordPattern.TOTAL_SERIALISM)

/** [index] 번째 화음이 한 번에 이어 울리는 박의 수. 치는 방식이 화음마다의 길이를 따르지 않으면 null 이다. */
fun ChordSample.Varied.beatsOf(index: Int, placement: ChordPlacement?): Double? {
    if (variation.pattern in SERIAL_PATTERNS) return null
    val played = voicedProgressionOf(this, placement).playedBy(ChordVariation(pattern = variation.pattern))
    val cues = played.phrase.cues.dropWhile { it.chordIndex != index }
    val endTick = cues.firstOrNull { it.chordIndex != index }?.startTick ?: played.phrase.endTick
    return MelodyScore(beatsPerBar = played.beatsPerBar).beatsIn(endTick - cues.first().startTick)
}

/**
 * 여러 음이 함께 울리므로 멜로디보다 줄인다. 베이스와 합친 크기가 치는 방식들의 가운데에서 멜로디 한 줄보다 1~2dB 작도록
 * K 가중(ITU-R BS.1770)으로 쟀다. 아르페지오는 음이 금세 잦아들어 줄이지 않는다.
 */
private val MelodyInstrument.chordVolume: Float
    get() = when (this) {
        MelodyInstrument.PIANO -> 0.4f
        MelodyInstrument.ARPEGGIO -> 1f
        else -> 0.5f
    }
private const val BASS_VOLUME = 0.65f

/** 화음을 이 악기로 칠 때 베이스를 칠 악기. 실제 악기 같은 소리와 8비트 소리를 섞지 않는다. */
private val MelodyInstrument.bass: MelodyInstrument
    get() = if (patch == null) MelodyInstrument.BASS_GUITAR else MelodyInstrument.BASS

/** 화음을 이 악기로 칠 때 가락을 부를 악기. */
private val MelodyInstrument.singer: MelodyInstrument
    get() = if (this == MelodyInstrument.PIANO) MelodyInstrument.PIANO else partner

/** 이 악기와 겹쳐도 서로 묻히지 않는 다른 소리. */
private val MelodyInstrument.partner: MelodyInstrument
    get() = if (this == MelodyInstrument.LEAD) MelodyInstrument.SOFT_LEAD else MelodyInstrument.LEAD

/** 레이어의 볼륨이 아니라 음마다의 세기를 바꿔야, 이미 볼륨을 정해 둔 레이어에 이어 붙여도 들은 세기로 남는다. */
internal fun List<MelodyNote>.struck(scale: Float): List<MelodyNote> = map { note ->
    note.copy(velocity = (note.velocity * scale).roundToInt().coerceAtMost(MelodyNote.MAX_VELOCITY))
}

/** 화음 하나나 잇는 방법의 예를 정해진 모양대로 들려주는 것. 베이스를 떼면 그 모양이 들리지 않는다. */
private val ChordSample.Passage.isShape: Boolean get() = this is ChordSample.Single || this is ChordSample.Connected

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
    ChordPattern.CALL_AND_RESPONSE -> callAndResponse()
    ChordPattern.OFF_BEAT -> offBeat()
    ChordPattern.ANTICIPATION -> anticipation()
    ChordPattern.SWING -> swing()
    ChordPattern.CHARLESTON -> charleston()
    ChordPattern.TRESILLO -> tresillo()
    ChordPattern.COMPOUND_METER -> compoundMeter()
    ChordPattern.HEMIOLA -> hemiola()
    ChordPattern.THREE_AGAINST_TWO -> threeAgainstTwo()
    ChordPattern.FOUR_AGAINST_THREE -> fourAgainstThree()
    ChordPattern.POLYMETER -> polymeter()
    ChordPattern.FIVE_FOUR -> fiveFour()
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
    ChordPattern.QUARTER_TONES -> quarterTones()
    ChordPattern.TINTINNABULI -> tintinnabuli()
}
