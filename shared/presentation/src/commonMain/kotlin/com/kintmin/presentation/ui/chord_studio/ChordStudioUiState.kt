package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPhrase
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordTechniqueGroup
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ContrastFlow
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.NextChords
import com.kintmin.domain.chord_studio.model.SongForm
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.rule.after
import com.kintmin.domain.chord_studio.rule.approachesAt
import com.kintmin.domain.chord_studio.rule.arrange
import com.kintmin.domain.chord_studio.rule.arrangedAt
import com.kintmin.domain.chord_studio.rule.arrangedFor
import com.kintmin.domain.chord_studio.rule.bestFor
import com.kintmin.domain.chord_studio.rule.canDirect
import com.kintmin.domain.chord_studio.rule.continuedBy
import com.kintmin.domain.chord_studio.rule.flowOf
import com.kintmin.domain.chord_studio.rule.flowToContinue
import com.kintmin.domain.chord_studio.rule.harmonize
import com.kintmin.domain.chord_studio.rule.hasMelody
import com.kintmin.domain.chord_studio.rule.hasRoom
import com.kintmin.domain.chord_studio.rule.heading
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.leadingFeeling
import com.kintmin.domain.chord_studio.rule.linkTo
import com.kintmin.domain.chord_studio.rule.melodyUnder
import com.kintmin.domain.chord_studio.rule.movedInto
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.chord_studio.rule.pitchesIn
import com.kintmin.domain.chord_studio.rule.progression
import com.kintmin.domain.chord_studio.rule.recommendChords
import com.kintmin.domain.chord_studio.rule.recommendContrasts
import com.kintmin.domain.chord_studio.rule.recommendNextChords
import com.kintmin.domain.chord_studio.rule.recommendPhrases
import com.kintmin.domain.chord_studio.rule.recommendReplacements
import com.kintmin.domain.chord_studio.rule.recommendTechniques
import com.kintmin.domain.chord_studio.rule.replacing
import com.kintmin.domain.chord_studio.rule.singTune
import com.kintmin.domain.chord_studio.rule.songOver
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.domain.chord_studio.rule.tonicOf
import com.kintmin.domain.chord_studio.rule.withRootBass
import com.kintmin.domain.chord_studio.rule.withSmoothBass
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

data class ChordStudioUiState(
    /** 만들던 곡에서 열었을 때만 있다. */
    val placement: ChordPlacement? = null,
    val stage: Stage = Stage.CHOOSING,
    /** 처음 고르던 자리로 나오기 전에 보던 단계. 이어서 할 때 거기로 돌아간다. */
    val leftStage: Stage = Stage.LINKING,
    val startingPoint: StartingPoint = StartingPoint.THEME,
    val feeling: ChordFeeling? = null,
    /** 변주를 고를 때 앞에 둘 시대나 장르. */
    val style: ChordStyle? = null,
    /** 고를 화음이 시작하는 음. 함께 울릴 멜로디가 있으면 그 멜로디가 정한다. */
    val start: PitchName = PitchName(PitchLetter.C),
    /** 부드러운 소리는 배음이 적어 화음끼리의 차이가 작게 들린다. */
    val instrument: MelodyInstrument = MelodyInstrument.LEAD,
    val sounding: Sounding? = null,
    val openedSample: ChordSample.Plain? = null,
    /** 테마마다 바꿔 들은 곡. 아직 바꿔 듣지 않은 테마는 들어 있지 않다. */
    val browsedSongs: Map<SongTheme, BrowsedSongs> = emptyMap(),
    /** 지금 만드는 곡의 테마. 화음 하나에서 시작했으면 null 이다. */
    val theme: SongTheme? = null,
    /** 테마에서 시작한 곡을 고치는 줄을 펼쳐 두고 쓰는가. */
    val isSongOptionsExpanded: Boolean = false,
    /** 이은 화음. 화음을 고르는 자리로 돌아가도 남아 있고, 아직 시작하지 않았으면 null 이다. */
    val progression: ChordProgression? = null,
    /** 이은 화음 가운데 고른 것. 잇는 동안에만 있고, null 이면 맨 뒤에 이을 화음을 고르는 것이다. */
    val selectedLink: Int? = null,
    /** 아직 고르지 않았으면 null 이다. */
    val chosenWay: ChoosingWay? = null,
    /** 직접 고르고 있는 첫 화음이나 맨 뒤에 이을 화음. */
    val directChord: Chord = Chord(PitchName(PitchLetter.C), ChordKind.MAJOR),
    /** 맨 뒤에 이을 화음을 앞 화음보다 높이거나 낮출 쪽. 앱에 맡기면 null 이다. */
    val nextDirection: SoundDirection? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    /** 아직 변주를 고르지 않았으면 null 이다. */
    val chosenVariation: ChordVariation? = null,
    val canUndoVariation: Boolean = false,
    val canRedoVariation: Boolean = false,
    val techniqueGroup: ChordTechniqueGroup? = null,
    val openedTechnique: ChordTechnique? = null,
    /** 이은 화음에 얹은 멜로디. */
    val tune: Tune? = null,
    /** 들어 보고 고를 멜로디. */
    val tunes: List<Tune> = emptyList(),
    val hasMoreTunes: Boolean = false,
    /** 뼈대 음을 옮기려고 고른 마디. null 이면 멜로디를 통째로 바꾸는 것이다. */
    val selectedBar: Int? = null,
    val canUndoTune: Boolean = false,
    val canRedoTune: Boolean = false,
    /** 한 곡으로 펼칠 모양. */
    val songForm: SongForm = SongForm.VERSE_CHORUS,
    /** 펼칠 때 벗어날 흐름. 아직 고르지 않았으면 null 이다. */
    val chosenContrast: ThemeFlow? = null,
    /** 저장하려고 이름을 정하는 동안에만 있다. */
    val saving: Saving? = null,
) {
    /** 곡에 붙인 화음을 다시 연 것인가. */
    val isReopened: Boolean get() = placement?.section != null

    /** 차례와 상관없이 오갈 단계. 이미 멜로디가 있는 자리에는 새로 얹지도, 한 곡으로 펼치지도 않는다. */
    val stages: List<Stage>
        get() = if (canAddTune) {
            listOf(Stage.LINKING, Stage.VARYING, if (tune == null) Stage.CHOOSING_TUNE else Stage.EDITING_TUNE, Stage.ARRANGING)
        } else {
            listOf(Stage.LINKING, Stage.VARYING)
        }

    /** 되풀이할 멜로디가 없으면 한 곡으로 펼칠 것이 없고, 뒤에 다른 것이 있으면 늘어난 구간이 겹친다. */
    fun canGoTo(stage: Stage): Boolean = stage != Stage.ARRANGING || tune != null && placement?.hasRoom != false

    /** 뒤로 가면 보일 단계. null 이면 화면을 닫는다. 지나온 단계를 거슬러 가지 않고 처음 고르던 자리로 간다. */
    val previousStage: Stage?
        get() = when {
            // 얹어 둔 멜로디를 다른 것으로 바꾸려고 목록을 연 것이다.
            stage == Stage.CHOOSING_TUNE && tune != null -> Stage.EDITING_TUNE
            // 다시 연 화음에는 처음 고르는 자리가 없다.
            stage == Stage.CHOOSING || isReopened -> null
            else -> Stage.CHOOSING
        }

    /** 지금 고르는 화음이 이어질 데. 화음을 고르는 자리에서는 만들던 곡의 앞 화음뿐이고, 그것도 없으면 null 이다. */
    val soFar: ChordProgression? = if (stage == Stage.CHOOSING) placement?.flowToContinue else progression

    /** [soFar] 의 테마. 손에 든 화음이 아니라 앞에 붙여 둔 곡을 이을 때는 그 곡의 것이다. */
    val themeSoFar: SongTheme? = if (stage == Stage.CHOOSING) placement?.precedingSong?.theme else theme

    /** 지금 몇째 화음을 고르는가. */
    val linkToChoose: Int = selectedLink ?: soFar?.links.orEmpty().size

    /** 지금 고르는 화음과 함께 울릴 멜로디. 만들던 곡이 없거나 비어 있으면 null 이다. */
    val melody: HeardMelody? by lazy {
        val variation = if (stage == Stage.CHOOSING) placement?.precedingSong?.variation else variation
        placement?.melodyUnder(soFar?.links.orEmpty(), linkToChoose, variation?.pattern ?: ChordPattern.BLOCK)
    }

    /** 앞 화음이나 함께 울릴 멜로디가 있으면 시작음이 거기에 맞춰 정해지고, 테마의 흐름에는 제 으뜸음이 있다. */
    val canChooseStart: Boolean get() = startingPoint == StartingPoint.CHORD && soFar == null && melody == null

    val chords: List<Chord> by lazy { recommendChords(feeling).map(::chordOf) }

    /** 이어 가는 느낌. 고른 것이 없으면 테마의 느낌을, 테마도 없으면 첫 화음의 느낌을 잇는다. */
    val feelingSoFar: ChordFeeling? = feeling ?: themeSoFar?.feeling ?: soFar?.leadingFeeling

    /** 지금 고르는 화음의 높낮이를 고를 수 있는가. */
    val canChooseDirection: Boolean by lazy { stage == Stage.LINKING && varied?.canDirect(linkToChoose, placement) == true }

    /** 지금 고르는 화음이 앞 화음에서 움직일 쪽. 앱에 맡기면 null 이다. */
    val direction: SoundDirection? by lazy {
        (if (selectedLink == null) nextDirection else progression?.links?.get(selectedLink)?.direction).takeIf { canChooseDirection }
    }

    private val allNextChords: List<LinkedChord> by lazy {
        when {
            soFar == null -> emptyList()
            selectedLink == null -> recommendNextChords(soFar, melody)
            else -> recommendReplacements(soFar, selectedLink, melody)
        }.headed()
    }

    /** 고른 화음 자리에 놓으면 다음 화음으로 끌고 가는 것. */
    val approaches: Map<ChordSubstitution, LinkedChord> by lazy {
        selectedLink?.let { soFar?.approachesAt(it) }.orEmpty()
            .mapNotNull { (way, link) -> listOf(link).headed().firstOrNull()?.let { way to it } }
            .toMap()
    }

    /** 고르는 자리에 올 화음. */
    val nextChords: NextChords by lazy {
        if (soFar == null || selectedLink == null) {
            allNextChords.arrangedFor(feelingSoFar, melody)
        } else {
            allNextChords.arrangedAt(soFar, selectedLink, feelingSoFar, melody)
        }
    }

    /** 이은 화음의 베이스를 한 걸음씩 이을 수 있는가. */
    val canSmoothBass: Boolean by lazy { progression?.let { it.withSmoothBass != it.withRootBass } == true }

    /** 이은 화음의 베이스가 움직이는 모양. 화음마다 따로 골랐으면 null 이다. */
    val bassMotion: BassMotion? by lazy {
        when (progression) {
            progression?.withRootBass -> BassMotion.ROOT
            progression?.withSmoothBass -> BassMotion.SMOOTH
            else -> null
        }
    }

    /** 이은 화음이 따르는 테마의 흐름. 테마와 다른 길로 갔으면 null 이다. */
    val flow: ThemeFlow? by lazy { progression?.let { theme?.flowOf(it) } }

    /** 아직 들은 것이 없을 때 소리를 바꾸면 들려줄 것. */
    val firstSample: ChordSample?
        get() = when {
            startingPoint == StartingPoint.THEME -> songOf(SongTheme.entries.first())
            choosingWay == ChoosingWay.DIRECT -> directSample
            soFar == null -> ChordSample.Single(chords.first())
            choosingWay == ChoosingWay.PHRASE -> phrases.firstOrNull()?.let(::previewOf)
            else -> (nextChords.matching + nextChords.others).firstOrNull()?.let(::previewOf)
        }

    /** 붙일 자리에 이미 멜로디가 있으면 새로 얹지 않는다. */
    val canAddTune: Boolean = placement?.hasMelody != true
    val variation: ChordVariation = chosenVariation ?: ChordVariation()
    val varied: ChordSample.Varied? = progression?.let { ChordSample.Varied(it, variation, tune.takeIf { canAddTune }, theme) }

    /** 맨 뒤에만 넷씩 잇는다. 이을 자리에 멜로디가 있으면, 그 멜로디를 모르고 지은 흐름은 곳곳에서 부딪친다. */
    val canLinkPhrases: Boolean = soFar != null && selectedLink == null && canAddTune

    val choosingWays: List<ChoosingWay> = if (canLinkPhrases) ChoosingWay.entries else ChoosingWay.entries - ChoosingWay.PHRASE

    /** 테마에서 시작한 곡은 어디로 가는지부터, 화음에서 시작한 곡은 화음 하나하나부터 고르게 한다. */
    val choosingWay: ChoosingWay = when {
        chosenWay == ChoosingWay.DIRECT -> ChoosingWay.DIRECT
        !canLinkPhrases -> ChoosingWay.CHORD
        else -> chosenWay ?: if (themeSoFar != null) ChoosingWay.PHRASE else ChoosingWay.CHORD
    }

    /** 테마에서 시작한 곡은 이미 다 갖추고 있다. 흐름만 두고 나머지를 접어야 고칠 생각이 없는 사람이 다음에 할 일을 찾는다. */
    val canFoldSongOptions: Boolean = theme != null && canAddTune && selectedLink == null
    val isSongOptionsFolded: Boolean = canFoldSongOptions && !isSongOptionsExpanded

    /** 맨 뒤에 한꺼번에 이을 화음. */
    val phrases: List<ChordPhrase> by lazy {
        val song = when {
            soFar == null -> null
            stage == Stage.CHOOSING -> placement?.precedingSong?.copy(progression = soFar) ?: ChordSample.Varied(soFar, variation)
            else -> varied
        }
        song?.let { recommendPhrases(it, feelingSoFar, placement) }.orEmpty()
    }

    /** 지금 저장하거나 붙이면 남을 것. 보던 단계에서 통째로 들어 보던 것과 같아야 한다. */
    val made: ChordSample?
        get() = if ((if (stage == Stage.CHOOSING) leftStage else stage) == Stage.ARRANGING) arranged else varied

    /** 저장하거나 반영하지 않고 나가면 사라질 것이 있다. 만들던 곡에 새로 붙이려던 것은 나갔다 와도 남아 있다. */
    val isDirty: Boolean get() = if (placement == null) progression != null else isReopened && varied != placement.section?.song

    val sung: SungTune? by lazy { varied?.let { singTune(it, placement) } }

    /** 한 곡으로 펼칠 때 벗어날 수 있는 흐름. */
    val contrasts: List<ContrastFlow> by lazy { varied?.let { recommendContrasts(it, feelingSoFar) }.orEmpty() }

    /** 벗어날 흐름. 고른 뒤에 만든 토막이 바뀌어 더는 권하지 않는 흐름이면 첫째로 간다. */
    val contrast: ContrastFlow? get() = contrasts.find { it.flow == chosenContrast } ?: contrasts.firstOrNull()

    /** 만든 토막을 한 곡으로 펼친 것. */
    val arranged: ChordSample.Arranged? by lazy {
        varied?.let { arrange(it, songForm, contrasts.sortedByDescending { flow -> flow == contrast }, placement) }
    }

    /** [arranged] 의 악보. 구간이 몇 마디인지는 쳐 봐야 안다. */
    val arrangedScore: MelodyScore? by lazy { arranged?.let { performChords(it, ChordPattern.BLOCK, instrument, placement = placement).score } }

    /** 펼친 곡의 길이. 만들던 곡에 붙이면 그 곡의 빠르기로 울린다. */
    val songLength: Duration by lazy {
        arrangedScore?.run { copy(bpm = placement?.score?.bpm ?: bpm).msOf(chordSections.last().endTick).milliseconds } ?: Duration.ZERO
    }

    val isSongPlaying: Boolean get() = sounding?.sample is ChordSample.Arranged

    /** [arranged] 가운데 지금 울리는 구간. */
    val soundingPart: Int?
        get() {
            val (sample, index) = sounding ?: return null
            return if (sample is ChordSample.Arranged && index != null) sample.from + index else null
        }
    private val allTechniques: List<ChordTechnique> by lazy {
        progression?.let { recommendTechniques(it, placement) }.orEmpty()
            // 베이스가 없는 방식으로 치는 동안에는 골라도 들리지 않는다.
            .filter { variation.pattern.hasBass || it !is ChordBassLine }
    }
    val techniques: List<ChordTechnique> get() = allTechniques.filter { techniqueGroup == null || it.group == techniqueGroup }

    /** 이은 화음 가운데 지금 울리는 자리. 아직 잇지 않은 추천이 울릴 때는 이은 화음 바로 뒤를 가리킨다. */
    val soundingLink: Int?
        get() = sounding?.let { (sample, index) ->
            when (sample) {
                is ChordSample.Linked -> index?.let { sample.from + it }
                is ChordSample.Varied -> index
                is ChordSample.Single, is ChordSample.Connected, is ChordSample.Arranged -> null
            }
        }

    /** [next] 를 고르는 자리에 놓은 것. */
    fun previewOf(next: LinkedChord): ChordSample? =
        soFar?.let { sampleOf(if (selectedLink == null) it + next else it.replacing(selectedLink, next.chord, next.direction)) }

    /** 직접 고른 화음을 맨 뒤에 이을 때의 한 자리. 이을 데가 없으면 null 이다. */
    val directNext: LinkedChord? by lazy { soFar?.linkTo(directChord)?.let { listOf(it).headed().firstOrNull() ?: it } }

    /** 직접 고른 화음을 고른 뒤와 같은 소리로 들려주는 것. */
    val directSample: ChordSample? get() = directNext.let { if (it == null) ChordSample.Single(directChord) else previewOf(it) }

    /** [phrase] 를 맨 뒤에 이은 것. */
    fun previewOf(phrase: ChordPhrase): ChordSample? = soFar?.let { sampleOf(it + phrase) }

    /** 고른 높낮이대로 놓은 것. 그쪽에 놓을 데가 없는 화음은 뺀다. */
    private fun List<LinkedChord>.headed(): List<LinkedChord> {
        val direction = direction
        return if (direction == null || varied == null) this else heading(direction, varied, linkToChoose, placement)
    }

    /** 고른 뒤와 같은 소리가 나게, 잇거나 이어받을 변주와 멜로디로 들려준다. */
    private fun sampleOf(changed: ChordProgression): ChordSample? =
        if (stage == Stage.CHOOSING) placement?.continuedBy(changed) ?: ChordSample.Linked(changed) else varied?.copy(progression = changed)

    /** 종류마다 들려줄 화음. 함께 울릴 멜로디에 가장 어울리는 음에서 시작하고, 멜로디가 없으면 [start] 에서 시작한다. */
    fun chordOf(kind: ChordKind): Chord = melody?.let(kind::bestFor) ?: Chord(start, kind).simplest

    /** [theme] 을 들려주는 곡. 이미 있는 멜로디에 까는 화음은 테마마다 하나뿐이고, 그 멜로디에서 찾는다. */
    fun songOf(theme: SongTheme): ChordSample.Varied = when {
        placement != null && !canAddTune -> theme.harmonize(placement)
        else -> browsedSongs[theme]?.current ?: songOn(theme, theme.flows.first())
    }

    /** [theme] 이 정한 대로 [flow] 위에서 부르는 곡. 만들던 곡이 있으면 그 곡의 조로 옮겨 앞 화음에 잇는다. */
    fun songOn(theme: SongTheme, flow: ThemeFlow): ChordSample.Varied {
        val tonic = placement?.tonicOf(theme)
        val moved = tonic?.let(flow.progression::movedTo) ?: melody?.let(flow.progression::movedInto)
        return theme.songOver(moved?.after(placement?.preceding.orEmpty()) ?: flow.progression, placement)
    }

    /** [feeling] 을 고르면 나올 화음 수. */
    fun chordCount(feeling: ChordFeeling): Int =
        if (soFar == null) recommendChords(feeling).size else allNextChords.count { feeling in it.impression.feelings }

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

    /** 무엇을 골라 곡을 시작하는가. */
    enum class StartingPoint { THEME, CHORD }

    /** 화음을 어디서 고르는가. */
    enum class ChoosingWay {
        /** 권하는 화음에서 하나씩. */
        CHORD,

        /** 맨 뒤에 이을 때, 권하는 흐름에서 넷씩. */
        PHRASE,

        /** 근음과 종류로 하나씩. */
        DIRECT,
    }

    enum class BassMotion {
        /** 늘 근음을 짚는다. */
        ROOT,

        /** 가운데 몇 군데에서 다른 음을 짚어 한 걸음씩 잇는다. */
        SMOOTH,
    }

    enum class Stage {
        CHOOSING,
        LINKING,
        VARYING,
        CHOOSING_TUNE,
        EDITING_TUNE,
        ARRANGING,
        ;

        val isTuning: Boolean get() = this == CHOOSING_TUNE || this == EDITING_TUNE
    }

    /** [songs] 는 들은 차례대로고 [index] 번째를 보고 있다. */
    data class BrowsedSongs(val songs: List<ChordSample.Varied>, val index: Int) {
        val current: ChordSample.Varied get() = songs[index]
    }

    /** [initialName] 은 이름 칸에 미리 채워 둘 이름이다. */
    data class Saving(val sample: ChordSample, val initialName: String, val lengthMs: Long)

    /**
     * [sample] 의 [index] 번째 화음이나 구간이 울리고 있다. 만들던 곡의 앞 마디부터 들려주는 동안에는 null 이다. [bar] 는 얹은
     * 멜로디의 몇째 마디인지다.
     */
    data class Sounding(val sample: ChordSample, val index: Int?, val bar: Int? = null)
}
