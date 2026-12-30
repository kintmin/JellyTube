package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.audio_media.model.AudioMediaListBySecret
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.chord_studio.model.SongForm
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.domain.chord_studio.rule.after
import com.kintmin.domain.chord_studio.rule.chordPlacementAt
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.chord_studio.rule.pitchesIn
import com.kintmin.domain.chord_studio.rule.place
import com.kintmin.domain.chord_studio.rule.progression
import com.kintmin.domain.chord_studio.rule.progressionOf
import com.kintmin.domain.chord_studio.rule.recommendTunes
import com.kintmin.domain.chord_studio.rule.reopening
import com.kintmin.domain.chord_studio.repository.ChordStudioRepository
import com.kintmin.domain.chord_studio.usecase.FetchSongOptionsExpandedFlowUseCase
import com.kintmin.domain.chord_studio.usecase.UpdateSongOptionsExpandedUseCase
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import com.kintmin.domain.melody_studio.usecase.CreateMelodyProjectUseCase
import com.kintmin.domain.melody_studio.usecase.ReleaseMelodySaveUseCase
import com.kintmin.domain.melody_studio.usecase.ReserveMelodySaveUseCase
import com.kintmin.domain.melody_studio.usecase.SuggestMelodySongNameUseCase
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale
import com.kintmin.presentation.port.background_work.StartMelodySave
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.BassMotion
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.ChoosingWay
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.StartingPoint
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.time.Duration.Companion.milliseconds
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChordStudioViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private var isSounding = false
    private var positionMs = 0L
    private var playedScore: MelodyScore? = null
    private val melodyPlayer = mockk<MelodyPlayer>(relaxed = true) {
        every { isPlaying } answers { isSounding }
        every { currentPositionMs } answers { positionMs }
        every { play(any(), any(), any()) } answers {
            playedScore = firstArg()
            positionMs = secondArg()
            isSounding = true
        }
        every { pause() } answers { isSounding = false }
    }
    private val playbackController = mockk<PlaybackController>(relaxed = true)

    private val major = ChordSample.Single(ChordKind.MAJOR)
    private val minor = ChordSample.Single(ChordKind.MINOR)

    private val createdScores = mutableListOf<MelodyScore>()
    private var creation = Result.success(PROJECT_ID)
    private val savingProjectIds = mutableSetOf<Int>()
    private val melodyProjectRepository = mockk<MelodyProjectRepository> {
        every { observeProjects() } returns flowOf(emptyList())
        coEvery { createProject(any(), any()) } answers {
            createdScores += secondArg<MelodyScore>()
            creation
        }
        every { reserveSaving(any()) } answers { savingProjectIds.add(firstArg()) }
        every { releaseSaving(any()) } answers { savingProjectIds -= firstArg<Int>() }
    }

    private val audioMediaRepository = mockk<AudioMediaRepository> {
        every { getAudioMediaListBySecretFlow() } returns flowOf(AudioMediaListBySecret(general = emptyList(), secret = emptyList()))
    }

    /** 곡으로 만들어 달라고 맡긴 프로젝트와 곡 이름. */
    private val startedSaves = mutableListOf<Pair<Int, String?>>()
    private var start = Result.success(Unit)
    private val startMelodySave = mockk<StartMelodySave> {
        every { start(any(), any()) } answers {
            startedSaves += firstArg<Int>() to secondArg<String?>()
            start
        }
    }

    private val chordStudioRepository = object : ChordStudioRepository {
        private val isExpanded = MutableStateFlow(false)

        override fun getSongOptionsExpandedFlow(): Flow<Boolean> = isExpanded
        override suspend fun updateSongOptionsExpanded(isExpanded: Boolean): Result<Unit> {
            this.isExpanded.value = isExpanded
            return Result.success(Unit)
        }
    }

    private fun viewModel() = ChordStudioViewModel(
        melodyPlayer,
        playbackController,
        SuggestMelodySongNameUseCase(audioMediaRepository, melodyProjectRepository),
        CreateMelodyProjectUseCase(melodyProjectRepository),
        ReserveMelodySaveUseCase(melodyProjectRepository),
        ReleaseMelodySaveUseCase(melodyProjectRepository),
        startMelodySave,
        notificationNotice = mockk(relaxed = true),
        FetchSongOptionsExpandedFlowUseCase(chordStudioRepository),
        UpdateSongOptionsExpandedUseCase(chordStudioRepository),
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `화면을 벗어나면 소리를 멈춘다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(major))

        viewModel.sendIntent(ChordStudioIntent.OnStop)

        assertFalse(isSounding)
        assertNull(viewModel.uiState.value.sounding)
    }

    @Test
    fun `목록이 바뀌면 사라졌을지 모르는 소리를 멈춘다`() {
        listOf(
            ChordStudioIntent.OnSelectFeeling(ChordFeeling.SAD),
            ChordStudioIntent.OnSelectStyle(ChordGenre.JAZZ),
            ChordStudioIntent.OnSelectStart(PitchName(PitchLetter.D)),
            ChordStudioIntent.OnSelectChoosingWay(ChoosingWay.PHRASE),
            ChordStudioIntent.OnSelectSongForm(SongForm.RONDO),
        ).forEach { change ->
            val viewModel = viewModel()
            viewModel.sendIntent(ChordStudioIntent.OnClickSample(major))

            viewModel.sendIntent(change)

            assertFalse(isSounding)
        }
    }

    @Test
    fun `소리를 바꾸면 듣던 것을 그 소리로 다시 들려준다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(minor))

        viewModel.sendIntent(ChordStudioIntent.OnSelectInstrument(MelodyInstrument.BASS))

        assertEquals(performChords(minor, ChordPattern.BLOCK, MelodyInstrument.BASS).score, playedScore)
    }

    @Test
    fun `틀어 둔 곡은 멈추고 들려준다`() {
        every { playbackController.isPlaying } returns true

        viewModel().sendIntent(ChordStudioIntent.OnClickSample(major))

        verify { playbackController.pause() }
        assertTrue(isSounding)
    }

    @Test
    fun `이은 화음은 지금 울리는 것을 보이고 다 울리면 첫 화음으로 돌아온다`() {
        val sample = ChordSample.Connected(ChordConnection.FUNCTIONAL_HARMONY)
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(sample))
        val performance = performChords(sample, ChordPattern.BLOCK, viewModel.uiState.value.instrument)
        val chords = sample.pitchesIn(placement = null)

        positionMs = performance.score.msOf(performance.cues[1].startTick)
        dispatcher.scheduler.advanceTimeBy(1_000)
        assertEquals(chords[1], viewModel.uiState.value.chordToShow(sample))

        isSounding = false
        dispatcher.scheduler.advanceTimeBy(1_000)
        assertNull(viewModel.uiState.value.sounding)
        assertEquals(chords.first(), viewModel.uiState.value.chordToShow(sample))
    }

    @Test
    fun `듣던 화음을 열면 이어 들려주고 다른 화음을 열면 멈춘다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(major))

        viewModel.sendIntent(ChordStudioIntent.OnClickShowChord(major))
        assertTrue(isSounding)

        viewModel.sendIntent(ChordStudioIntent.OnClickShowChord(minor))
        assertFalse(isSounding)
    }

    @Test
    fun `보던 화음을 닫으면 소리도 멈춘다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnClickShowChord(major))
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(major))

        viewModel.sendIntent(ChordStudioIntent.OnDismissChord)

        assertFalse(isSounding)
    }

    @Test
    fun `들어 본 화음을 이으면 끊지 않고, 듣지 않은 화음을 이으면 멈춘다`() {
        val start = ChordProgression(ChordKind.MAJOR)
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(start))
        val (heard, other) = viewModel.uiState.value.nextChords.matching
        viewModel.sendIntent(ChordStudioIntent.OnClickNext(heard))

        viewModel.sendIntent(ChordStudioIntent.OnClickLink(heard))
        assertTrue(isSounding)

        viewModel.sendIntent(ChordStudioIntent.OnClickLink(other))
        assertFalse(isSounding)
        assertEquals(start + heard + other, viewModel.uiState.value.progression)
    }

    @Test
    fun `잇기와 시작음 바꾸기, 새로 시작하기를 하나씩 되돌리고 다시 한다`() {
        val viewModel = viewModel()
        val steps = mutableListOf<ChordProgression?>()
        fun change(intent: ChordStudioIntent) {
            viewModel.sendIntent(intent)
            steps += viewModel.uiState.value.progression
        }
        change(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        change(ChordStudioIntent.OnClickLink(viewModel.uiState.value.nextChords.matching.first()))
        change(ChordStudioIntent.OnSelectStart(PitchName(PitchLetter.D)))
        change(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MINOR)))
        assertEquals(steps, steps.distinct())

        steps.dropLast(1).reversed().forEach { step ->
            viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
            assertEquals(step, viewModel.uiState.value.progression)
        }
        assertFalse(viewModel.uiState.value.canUndo)

        steps.drop(1).forEach { step ->
            viewModel.sendIntent(ChordStudioIntent.OnClickRedo)
            assertEquals(step, viewModel.uiState.value.progression)
        }
        assertFalse(viewModel.uiState.value.canRedo)
    }

    @Test
    fun `처음 고르는 자리에서 시작음을 바꾸면 고를 화음만 옮기고, 이어 둔 화음은 그대로 둔다`() {
        val viewModel = viewModel()
        val linked = ChordProgression(ChordKind.MAJOR)
        viewModel.sendIntent(ChordStudioIntent.OnSelectStartingPoint(StartingPoint.CHORD))
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(linked))
        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING))

        viewModel.sendIntent(ChordStudioIntent.OnSelectStart(PitchName(PitchLetter.D)))

        assertEquals(linked, viewModel.uiState.value.progression)
        assertFalse(viewModel.uiState.value.canUndo)
        assertEquals(setOf(PitchName(PitchLetter.D)), viewModel.uiState.value.chords.map { it.root }.toSet())
    }

    /** 지금 변주로 칠 때 [link] 번째 화음이 울리기 시작하는 자리. */
    private fun ChordStudioViewModel.startTickOf(link: Int): Int = uiState.value.run {
        performChords(checkNotNull(varied), ChordPattern.BLOCK, instrument, placement = placement).cues.first { it.chordIndex == link }.startTick
    }

    private fun themedViewModel(viewModel: ChordStudioViewModel = viewModel()) = viewModel.apply {
        sendIntent(ChordStudioIntent.OnChooseTheme(SongTheme.RAINY_WINDOW))
    }

    @Test
    fun `이을 화음은 앞 화음부터, 테마의 변주와 멜로디로 들려주고 다시 누르면 멈춘다`() {
        val viewModel = themedViewModel()
        val (last, varied) = viewModel.uiState.value.run { checkNotNull(progression).links.lastIndex to checkNotNull(varied) }
        val next = viewModel.uiState.value.nextChords.matching.first()

        viewModel.sendIntent(ChordStudioIntent.OnClickNext(next))
        assertEquals(scoreOf(varied.copy(progression = varied.progression + next), viewModel), playedScore)
        assertEquals(playedScore?.msOf(viewModel.startTickOf(last)), positionMs)

        viewModel.sendIntent(ChordStudioIntent.OnClickNext(next))
        assertFalse(isSounding)
    }

    @Test
    fun `넷씩 이으면 들은 그대로 한꺼번에 붙어 끊기지 않고, 되돌리기 한 번에 함께 빠진다`() {
        val viewModel = themedViewModel()
        val before = checkNotNull(viewModel.uiState.value.varied)
        viewModel.uiState.value.phrases.forEach { phrase ->
            viewModel.sendIntent(ChordStudioIntent.OnClickPhrase(phrase))
            assertEquals(playedScore?.msOf(viewModel.startTickOf(before.progression.links.lastIndex)), positionMs)

            viewModel.sendIntent(ChordStudioIntent.OnLinkPhrase(phrase))
            assertTrue(isSounding)
            assertEquals(before.copy(progression = before.progression + phrase), viewModel.uiState.value.varied)
            assertEquals(viewModel.uiState.value.varied, viewModel.uiState.value.sounding?.sample)

            viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
            assertEquals(before, viewModel.uiState.value.varied)
        }
    }

    @Test
    fun `고른 화음은 앞 화음부터 들려주고 다음 화음까지 울리면 멈춘다`() {
        mapOf(viewModel() to 0, openedViewModel() to placement.startTick).forEach { (viewModel, offset) ->
            themedViewModel(viewModel)

            viewModel.sendIntent(ChordStudioIntent.OnSelectLink(2))
            val score = checkNotNull(playedScore)
            fun startMsOf(link: Int) = score.msOf(offset + viewModel.startTickOf(link))
            assertEquals(startMsOf(1), positionMs)

            positionMs = startMsOf(3)
            dispatcher.scheduler.advanceTimeBy(1_000)
            assertEquals(3, viewModel.uiState.value.soundingLink)

            positionMs = startMsOf(4)
            dispatcher.scheduler.advanceTimeBy(1_000)
            assertFalse(isSounding)
        }
    }

    @Test
    fun `들어 본 화음으로 바꾸면 끊지 않고, 듣지 않은 화음으로 바꾸면 바꾼 것을 들려준다`() {
        val viewModel = themedViewModel()
        fun candidate() = viewModel.uiState.value.nextChords.matching.first()
        viewModel.sendIntent(ChordStudioIntent.OnSelectLink(2))
        val heard = candidate()
        viewModel.sendIntent(ChordStudioIntent.OnClickNext(heard))
        playedScore = null

        viewModel.sendIntent(ChordStudioIntent.OnClickLink(heard))
        assertTrue(isSounding)
        assertNull(playedScore)
        assertEquals(heard.chord, viewModel.uiState.value.progression?.chords?.get(2))

        val unheard = candidate()
        viewModel.sendIntent(ChordStudioIntent.OnClickLink(unheard))
        assertEquals(unheard.chord, viewModel.uiState.value.progression?.chords?.get(2))
        assertTrue(isSounding)
        assertEquals(viewModel.uiState.value.varied, viewModel.uiState.value.sounding?.sample)
    }

    @Test
    fun `바꾸고 끼우고 옮기고 늘이고 뺀 것을 하나씩 되돌리고 다시 하면 그때 고른 자리도 돌아온다`() {
        val viewModel = themedViewModel()
        viewModel.sendIntent(ChordStudioIntent.OnSelectLink(2))
        fun shown() = viewModel.uiState.value.run { progression to selectedLink }
        val steps = mutableListOf(shown())
        fun change(intent: ChordStudioIntent) {
            viewModel.sendIntent(intent)
            steps += shown()
        }
        change(ChordStudioIntent.OnClickLink(viewModel.uiState.value.nextChords.matching.first { it.chord.kind.quality != null }))
        change(ChordStudioIntent.OnSelectBass(checkNotNull(shown().first).chords[2].kind.bassIntervals.last()))
        change(ChordStudioIntent.OnInsertLink)
        change(ChordStudioIntent.OnMoveLink(steps = 1))
        change(ChordStudioIntent.OnLengthenLink(halves = 1))
        change(ChordStudioIntent.OnRemoveLink)
        assertEquals(steps, steps.distinct())

        steps.dropLast(1).reversed().forEach { step ->
            viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
            assertEquals(step, shown())
        }
        steps.drop(1).forEach { step ->
            viewModel.sendIntent(ChordStudioIntent.OnClickRedo)
            assertEquals(step, shown())
        }
    }

    @Test
    fun `끼운 화음은 앞뒤와 다르게 울리고 바로 이어 고칠 수 있게 골라진다`() {
        val count = SongTheme.RAINY_WINDOW.flows.first().progression.links.size
        repeat(count) { index ->
            val viewModel = themedViewModel()
            viewModel.sendIntent(ChordStudioIntent.OnSelectLink(index))

            viewModel.sendIntent(ChordStudioIntent.OnInsertLink)

            val roots = checkNotNull(viewModel.uiState.value.progression).chords.map { it.root.pitchClass }
            assertEquals(count + 1, roots.size)
            assertEquals(index + 1, viewModel.uiState.value.selectedLink)
            assertTrue(roots[index + 1] !in listOfNotNull(roots[index], roots.getOrNull(index + 2)))
        }
    }

    @Test
    fun `고칠 수 없는 화음은 그대로 두고 알린다`() {
        val viewModel = viewModel()
        val events = mutableListOf<ChordStudioEvent>()
        // 울리는 동안에는 runTest 의 시계가 끝나지 않는다.
        val collecting = CoroutineScope(dispatcher).launch { viewModel.eventFlow.collect { events += it } }
        fun assertRefused(intent: ChordStudioIntent) {
            val before = viewModel.uiState.value.progression
            events.clear()
            viewModel.sendIntent(intent)
            assertEquals(before, viewModel.uiState.value.progression)
            assertTrue(events.single() is ChordStudioEvent.ShowToast)
        }
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        viewModel.sendIntent(ChordStudioIntent.OnSelectLink(0))
        assertRefused(ChordStudioIntent.OnRemoveLink)
        assertRefused(ChordStudioIntent.OnLengthenLink(halves = -1))

        viewModel.sendIntent(ChordStudioIntent.OnInsertLink)
        viewModel.sendIntent(ChordStudioIntent.OnSelectLink(0))
        // 같은 것을 잇달아 보내면 연타로 보고 거른다.
        viewModel.sendIntent(ChordStudioIntent.OnClickLink(viewModel.uiState.value.nextChords.matching.first()))
        assertRefused(ChordStudioIntent.OnInsertLink)
        collecting.cancel()
    }

    @Test
    fun `직접 고른 화음은 고르는 대로 들려주고 들은 그대로 이으며, 넘어가는 길의 이름은 권하는 화음을 이을 때와 같다`() {
        val chords = listOf(
            Chord(PitchName(PitchLetter.F), ChordKind.MINOR_7),
            Chord(PitchName(PitchLetter.F), ChordKind.MINOR_6),
            Chord(PitchName(PitchLetter.C), ChordKind.MAJOR, bassInterval = Interval.MAJOR_THIRD),
        )
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnSelectStartingPoint(StartingPoint.CHORD))
        viewModel.sendIntent(ChordStudioIntent.OnSelectChoosingWay(ChoosingWay.DIRECT))

        viewModel.sendIntent(ChordStudioIntent.OnSelectDirectChord(chords.first()))
        assertEquals(ChordSample.Single(chords.first()), viewModel.uiState.value.sounding?.sample)
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(chords.first())))
        chords.drop(1).forEach { chord ->
            viewModel.sendIntent(ChordStudioIntent.OnSelectDirectChord(chord))
            viewModel.sendIntent(ChordStudioIntent.OnClickLink(checkNotNull(viewModel.uiState.value.directNext)))
            assertTrue("$chord", isSounding)
        }

        assertEquals(progressionOf(chords), viewModel.uiState.value.progression)
    }

    @Test
    fun `이은 화음을 골라 두고 직접 고르면 그 화음을 바로 바꿔 들려주고, 되돌릴 수 있다`() {
        val chord = Chord(PitchName(PitchLetter.F, accidental = 1), ChordKind.DIMINISHED_7)
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(fourChords))
        viewModel.sendIntent(ChordStudioIntent.OnSelectChoosingWay(ChoosingWay.DIRECT))
        viewModel.sendIntent(ChordStudioIntent.OnSelectLink(1))
        val untouched = viewModel.uiState.value.directChord
        viewModel.sendIntent(ChordStudioIntent.OnStop)

        viewModel.sendIntent(ChordStudioIntent.OnSelectDirectChord(chord))
        assertTrue(isSounding)
        assertEquals(fourChords.chords.toMutableList().also { it[1] = chord }, viewModel.uiState.value.progression?.chords)
        assertEquals(untouched, viewModel.uiState.value.directChord)

        viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
        assertEquals(fourChords, viewModel.uiState.value.progression)
    }

    @Test
    fun `높낮이를 고르면 이을 화음을 그쪽으로 들려주고, 끊지 않고 들은 그대로 잇는다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        viewModel.sendIntent(ChordStudioIntent.OnSelectDirection(SoundDirection.UP))
        val next = viewModel.uiState.value.nextChords.matching.first()

        viewModel.sendIntent(ChordStudioIntent.OnClickNext(next))
        viewModel.sendIntent(ChordStudioIntent.OnClickLink(next))

        assertTrue(isSounding)
        assertEquals(SoundDirection.UP, viewModel.uiState.value.progression?.links?.last()?.direction)
    }

    @Test
    fun `이은 화음의 높낮이를 바꾸면 그 화음만 그쪽에 놓고 바로 들려준다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(fourChords))
        viewModel.sendIntent(ChordStudioIntent.OnSelectLink(1))
        viewModel.sendIntent(ChordStudioIntent.OnStop)

        viewModel.sendIntent(ChordStudioIntent.OnSelectDirection(SoundDirection.UP))

        assertTrue(isSounding)
        val expected = fourChords.links.mapIndexed { index, link -> if (index == 1) link.copy(direction = SoundDirection.UP) else link }
        assertEquals(expected, viewModel.uiState.value.progression?.links)
    }

    @Test
    fun `더 높일 데가 없는 화음은 그대로 두고 알린다`() {
        val viewModel = viewModel()
        val events = mutableListOf<ChordStudioEvent>()
        val collecting = CoroutineScope(dispatcher).launch { viewModel.eventFlow.collect { events += it } }
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        viewModel.sendIntent(ChordStudioIntent.OnSelectDirection(SoundDirection.UP))
        repeat(30) {
            val next = viewModel.uiState.value.nextChords.matching.firstOrNull() ?: return@repeat
            viewModel.sendIntent(ChordStudioIntent.OnClickLink(next))
        }
        assertEquals(emptyList<LinkedChord>(), viewModel.uiState.value.nextChords.matching)
        viewModel.sendIntent(ChordStudioIntent.OnSelectDirection(null))
        viewModel.linkFirst()
        val before = checkNotNull(viewModel.uiState.value.progression)
        viewModel.sendIntent(ChordStudioIntent.OnSelectLink(before.links.lastIndex))

        viewModel.sendIntent(ChordStudioIntent.OnSelectDirection(SoundDirection.UP))

        assertEquals(before, viewModel.uiState.value.progression)
        assertTrue(events.single() is ChordStudioEvent.ShowToast)
        collecting.cancel()
    }

    @Test
    fun `길이를 바꾸면 그 화음만 길어지고, 만들던 곡에 다른 소리가 있으면 뒤를 두고 다음 화음과 시간을 나눈다`() {
        fun ChordStudioViewModel.lengthenFirst(): List<Int> {
            sendIntent(ChordStudioIntent.OnStartLinking(fourChords))
            sendIntent(ChordStudioIntent.OnSelectLink(0))
            sendIntent(ChordStudioIntent.OnLengthenLink(halves = 1))
            return checkNotNull(uiState.value.progression).links.map { it.halves }
        }
        val halves = fourChords.links.map { it.halves }
        val empty = openedViewModel(emptyPlace)
        val withSound = openedViewModel()

        listOf(viewModel(), empty).forEach { assertEquals(listOf(halves[0] + 1) + halves.drop(1), it.lengthenFirst()) }
        assertEquals(listOf(halves[0] + 1, halves[1] - 1) + halves.drop(2), withSound.lengthenFirst())

        val events = mutableListOf<ChordStudioEvent>()
        val collecting = CoroutineScope(dispatcher).launch { withSound.eventFlow.collect { events += it } }
        withSound.sendIntent(ChordStudioIntent.OnLengthenLink(halves = 1))
        assertTrue(events.single() is ChordStudioEvent.ShowToast)
        collecting.cancel()
    }

    @Test
    fun `길어진 화음 뒤의 화음도 앞 화음부터 들려주고 울리는 것을 짚는다`() {
        val viewModel = themedViewModel()
        viewModel.sendIntent(ChordStudioIntent.OnSelectLink(1))
        viewModel.sendIntent(ChordStudioIntent.OnRemoveLink)
        val shortened = checkNotNull(viewModel.uiState.value.progression)

        viewModel.sendIntent(ChordStudioIntent.OnClickSample(shortened.sampleAt(2)))

        assertEquals(1, viewModel.uiState.value.soundingLink)
    }

    @Test
    fun `변주하다가 화음을 고르면 바꾸러 가고, 다른 단계로 옮기면 고른 것이 풀린다`() {
        val viewModel = themedViewModel()
        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.VARYING))
        fun shown() = viewModel.uiState.value.run { stage to selectedLink }

        viewModel.sendIntent(ChordStudioIntent.OnSelectLink(1))
        assertEquals(Stage.LINKING to 1, shown())

        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.VARYING))
        assertEquals(Stage.VARYING to null, shown())
    }

    @Test
    fun `고르는 자리로 돌아가면 소리는 멈추고 이은 화음은 남는다`() {
        val progression = ChordProgression(ChordKind.MAJOR)
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(progression))
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(ChordSample.Linked(progression)))

        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING))

        assertFalse(isSounding)
        assertEquals(Stage.CHOOSING, viewModel.uiState.value.stage)
        assertEquals(progression, viewModel.uiState.value.progression)
    }

    @Test
    fun `들어 본 변주를 고르면 끊지 않고, 듣지 않은 변주를 고르면 그것을 들려준다`() {
        val progression = ChordProgression(ChordKind.MAJOR)
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(progression))
        val swing = ChordSample.Varied(progression, viewModel.uiState.value.variation + ChordPattern.SWING)
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(swing))
        playedScore = null

        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ChordPattern.SWING))
        assertTrue(isSounding)
        assertNull(playedScore)

        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ScaleChange(Scale.DORIAN)))
        val dorian = ChordSample.Varied(progression, swing.variation + ScaleChange(Scale.DORIAN))
        assertEquals(scoreOf(dorian, viewModel), playedScore)
    }

    @Test
    fun `고른 변주를 다시 누르면 그것만 빠진다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ChordPattern.SWING))
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ScaleChange(Scale.DORIAN)))

        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ChordPattern.SWING))

        assertEquals(listOf(ScaleChange(Scale.DORIAN)), viewModel.uiState.value.variation.techniques)
    }

    @Test
    fun `다시 이으러 가거나 되돌려도 고른 변주는 남는다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        viewModel.sendIntent(ChordStudioIntent.OnClickLink(viewModel.uiState.value.nextChords.matching.first()))
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ChordPattern.SWING))
        val variation = viewModel.uiState.value.variation

        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.LINKING))
        viewModel.sendIntent(ChordStudioIntent.OnClickUndo)

        assertEquals(variation, viewModel.uiState.value.variation)
    }

    @Test
    fun `고친 곡의 테마를 다시 골라 처음부터 시작해도 고친 대로 되돌릴 수 있다`() {
        val viewModel = themedViewModel()
        val original = viewModel.uiState.value.varied
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ScaleChange(Scale.DORIAN)))
        val edited = viewModel.uiState.value.varied

        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(SongTheme.RAINY_WINDOW))
        assertEquals(original, viewModel.uiState.value.varied)

        viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
        assertEquals(edited, viewModel.uiState.value.varied)
    }

    @Test
    fun `테마를 고르면 들은 그대로 시작하고 울리던 것을 끊지 않는다`() {
        val viewModel = viewModel()
        val song = viewModel.uiState.value.songOf(SongTheme.RAINY_WINDOW)
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(song))

        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(SongTheme.RAINY_WINDOW))

        assertTrue(isSounding)
        assertEquals(song, viewModel.uiState.value.varied)
        assertEquals(Stage.LINKING, viewModel.uiState.value.stage)
    }

    private fun ChordStudioViewModel.songOf(theme: SongTheme) = uiState.value.songOf(theme)

    @Test
    fun `다른 곡으로 바꾸면 바로 들려주고, 앞에 들은 곡으로 돌아가며, 고르면 듣던 그 곡으로 시작한다`() {
        val theme = SongTheme.RAINY_WINDOW
        val viewModel = viewModel()
        val heard = mutableListOf(viewModel.songOf(theme))
        repeat(2) {
            viewModel.sendIntent(ChordStudioIntent.OnClickOtherSong(theme))
            heard += viewModel.songOf(theme)
            assertEquals(heard.last(), viewModel.uiState.value.sounding?.sample)
        }
        assertEquals(heard, heard.distinct())

        viewModel.sendIntent(ChordStudioIntent.OnClickPreviousSong(theme))
        assertEquals(heard[1], viewModel.songOf(theme))
        viewModel.sendIntent(ChordStudioIntent.OnClickOtherSong(theme))
        assertEquals(heard[2], viewModel.songOf(theme))

        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(theme))
        assertEquals(heard[2], viewModel.uiState.value.varied)
        assertTrue(isSounding)
    }

    @Test
    fun `한 테마의 곡을 바꿔도 다른 테마는 그대로고, 붙일 자리가 바뀌면 그 자리에 맞는 곡을 새로 들려준다`() {
        val theme = SongTheme.RAINY_WINDOW
        val viewModel = viewModel()
        val other = viewModel.songOf(SongTheme.FIRST_SNOW)
        viewModel.sendIntent(ChordStudioIntent.OnClickOtherSong(theme))
        assertEquals(other, viewModel.songOf(SongTheme.FIRST_SNOW))

        val preceding = precedingOf(PitchLetter.C)
        viewModel.sendIntent(ChordStudioIntent.OnOpenPlacement(placement.copy(preceding = preceding), pcmOf = { null }))
        val moved = viewModel.songOf(theme)
        viewModel.sendIntent(ChordStudioIntent.OnClickOtherSong(theme))

        assertEquals(preceding, moved.progression.preceding)
        assertEquals(preceding, viewModel.songOf(theme).progression.preceding)
        assertNotEquals(moved, viewModel.songOf(theme))
    }

    @Test
    fun `테마에서 시작한 곡을 고치는 줄은 접어 두고, 한 번 펼치면 다시 들어와도 펼쳐 둔다`() {
        val viewModel = themedViewModel()
        assertTrue(viewModel.uiState.value.isSongOptionsFolded)

        viewModel.sendIntent(ChordStudioIntent.OnToggleSongOptions)
        assertFalse(viewModel.uiState.value.isSongOptionsFolded)
        assertFalse(themedViewModel().uiState.value.isSongOptionsFolded)
        val reopening = openedViewModel(reopened)
        assertTrue(reopening.uiState.value.isSongOptionsExpanded)
        reopening.sendIntent(ChordStudioIntent.OnClosePlacement)
        assertTrue(reopening.uiState.value.isSongOptionsExpanded)

        viewModel.sendIntent(ChordStudioIntent.OnToggleSongOptions)
        assertTrue(viewModel.uiState.value.isSongOptionsFolded)
    }

    @Test
    fun `테마의 흐름을 바꾸면 화음만 달라지고 하나씩 바꿔 둔 것은 그대로다`() {
        val theme = SongTheme.SUMMER_FESTIVAL
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(theme))
        viewModel.sendIntent(ChordStudioIntent.OnSelectTempo(ChordTempo.SLOW))
        viewModel.sendIntent(ChordStudioIntent.OnSelectDynamics(ChordDynamics.SOFT))
        viewModel.sendIntent(ChordStudioIntent.OnSelectRhythm(TuneRhythm.LONG))
        val before = checkNotNull(viewModel.uiState.value.varied)

        viewModel.sendIntent(ChordStudioIntent.OnSelectFlow(theme.flows.last()))

        val after = checkNotNull(viewModel.uiState.value.varied)
        assertEquals(theme.flows.last(), viewModel.uiState.value.flow)
        assertEquals(before.copy(progression = after.progression), after)
        assertEquals(scoreOf(after, viewModel), playedScore)
    }

    @Test
    fun `베이스를 부드럽게 이으면 바로 들려주되 흐름과 멜로디는 그대로고, 하나만 따로 고르면 어느 쪽도 고른 것이 아니다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(SongTheme.SUMMER_FESTIVAL))
        val before = viewModel.uiState.value
        assertEquals(BassMotion.ROOT, before.bassMotion)

        viewModel.sendIntent(ChordStudioIntent.OnSelectBassMotion(BassMotion.SMOOTH))
        val smooth = viewModel.uiState.value
        assertEquals(BassMotion.SMOOTH, smooth.bassMotion)
        assertEquals(scoreOf(checkNotNull(smooth.varied), viewModel), playedScore)
        assertEquals(before.flow to before.sung?.notes, smooth.flow to smooth.sung?.notes)

        val slashed = checkNotNull(smooth.progression).chords.indexOfFirst { it.isSlash }
        viewModel.sendIntent(ChordStudioIntent.OnSelectLink(slashed))
        viewModel.sendIntent(ChordStudioIntent.OnSelectBass(Interval.UNISON))
        assertNull(viewModel.uiState.value.bassMotion)

        viewModel.sendIntent(ChordStudioIntent.OnSelectBassMotion(BassMotion.ROOT))
        assertEquals(before.progression?.chords, viewModel.uiState.value.progression?.chords)
    }

    @Test
    fun `고른 흐름을 다시 눌러도 뒤에 더 이은 화음은 남는다`() {
        val theme = SongTheme.NIGHT_DRIVE
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(theme))
        viewModel.linkFirst()
        val extended = viewModel.uiState.value.progression

        viewModel.sendIntent(ChordStudioIntent.OnSelectFlow(theme.flows.first()))

        assertEquals(extended, viewModel.uiState.value.progression)
    }

    @Test
    fun `테마를 고르기 전으로 되돌리면 화음과 변주, 멜로디, 따르던 느낌이 함께 돌아온다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.DREAM)))
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ChordPattern.SWING))
        viewModel.chooseTune()
        fun shown() = viewModel.uiState.value.run { varied to feelingSoFar }
        val mine = shown()

        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(SongTheme.SUMMER_FESTIVAL))
        val festival = shown()
        assertEquals(SongTheme.SUMMER_FESTIVAL.feeling, festival.second)

        viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
        assertEquals(mine, shown())

        viewModel.sendIntent(ChordStudioIntent.OnClickRedo)
        assertEquals(festival, shown())
    }

    @Test
    fun `테마를 고른 뒤 화음 하나에서 새로 시작하면 테마가 정한 것도 느낌도 따르지 않는다`() {
        val start = ChordProgression(ChordKind.MAJOR)
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(SongTheme.LAST_BATTLE))

        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(start))

        assertEquals(ChordSample.Varied(start, ChordVariation()), viewModel.uiState.value.varied)
        assertNull(viewModel.uiState.value.feelingSoFar)
    }

    @Test
    fun `다른 화음에서 새로 시작하면 앞에서 고른 변주와 멜로디를 두고 가고, 되돌리면 함께 돌아온다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ChordPattern.SWING))
        viewModel.chooseTune()
        val made = checkNotNull(viewModel.uiState.value.varied)
        assertNotNull(made.tune)

        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(made.progression))
        assertEquals(made, viewModel.uiState.value.varied)

        val start = ChordProgression(ChordKind.MINOR)
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(start))
        assertEquals(ChordSample.Varied(start, ChordVariation()), viewModel.uiState.value.varied)

        viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
        assertEquals(made, viewModel.uiState.value.varied)
    }

    @Test
    fun `만들던 것을 버리면 고르던 자리에 그대로 남아 처음부터 시작하고, 버린 것이 되돌리기로 딸려 오지 않는다`() {
        val viewModel = themedViewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        assertTrue(viewModel.uiState.value.canUndo)
        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING))

        viewModel.sendIntent(ChordStudioIntent.OnDiscardSong)

        assertEquals(Stage.CHOOSING, viewModel.uiState.value.stage)
        assertNull(viewModel.uiState.value.varied)
        assertFalse(viewModel.uiState.value.isDirty)

        val start = ChordProgression(ChordKind.MINOR)
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(start))
        assertEquals(ChordSample.Varied(start, ChordVariation()), viewModel.uiState.value.varied)
        assertFalse(viewModel.uiState.value.canUndo)
    }

    @Test
    fun `테마를 고른 뒤 직접 찍어 둔 화음에 이어도 테마가 정한 것은 따르지 않는다`() {
        val viewModel = themedViewModel(openedViewModel(placement.copy(preceding = precedingOf(PitchLetter.C))))
        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING))

        viewModel.linkFirst()

        val progression = checkNotNull(viewModel.uiState.value.progression)
        assertEquals(1, progression.links.size)
        assertEquals(ChordSample.Varied(progression, ChordVariation()), viewModel.uiState.value.varied)
    }

    @Test
    fun `변주와 멜로디는 지금 곡에서 고친 것만 되돌린다`() {
        val viewModel = viewModel()
        fun assertCanUndo(expected: Boolean) = viewModel.uiState.value.run {
            assertEquals(expected, canUndoVariation)
            assertEquals(expected, canUndoTune)
        }
        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(SongTheme.RAINY_WINDOW))
        assertCanUndo(false)
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ChordPattern.SWING))
        viewModel.sendIntent(ChordStudioIntent.OnClickFlip)
        assertCanUndo(true)

        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(SongTheme.FIRST_SNOW))
        assertCanUndo(false)

        viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
        assertCanUndo(true)
    }

    @Test
    fun `변주를 겹치고 덮어쓰고 뺀 것과 빠르기, 세기를 하나씩 되돌리고 다시 하며, 돌아간 대로 바로 들려준다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.VARYING))
        val steps = mutableListOf(viewModel.uiState.value.varied)
        listOf(
            ChordStudioIntent.OnToggleTechnique(ChordPattern.SWING),
            ChordStudioIntent.OnToggleTechnique(ChordVoicing.OPEN),
            ChordStudioIntent.OnToggleTechnique(ChordPattern.WALTZ),
            ChordStudioIntent.OnToggleTechnique(ChordVoicing.OPEN),
            ChordStudioIntent.OnSelectTempo(ChordTempo.entries.first { it != viewModel.uiState.value.variation.tempo }),
            ChordStudioIntent.OnSelectDynamics(ChordDynamics.entries.first { it != viewModel.uiState.value.variation.dynamics }),
        ).forEach { change ->
            viewModel.sendIntent(change)
            steps += viewModel.uiState.value.varied
        }
        assertEquals(steps.size, steps.toSet().size)

        fun assertHeard(step: ChordSample?) = viewModel.uiState.value.run {
            assertEquals(step, varied)
            assertEquals(step, sounding?.sample)
        }
        steps.dropLast(1).reversed().forEach { step ->
            viewModel.sendIntent(ChordStudioIntent.OnClickUndoVariation)
            assertHeard(step)
        }
        assertFalse(viewModel.uiState.value.canUndoVariation)

        steps.drop(1).forEach { step ->
            viewModel.sendIntent(ChordStudioIntent.OnClickRedoVariation)
            assertHeard(step)
        }
        assertFalse(viewModel.uiState.value.canRedoVariation)
    }

    @Test
    fun `고른 변주를 열면 지금 변주는 이어 들려주고 다른 것이 울리면 멈춘다`() {
        val viewModel = themedViewModel()
        val varied = checkNotNull(viewModel.uiState.value.varied)
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(varied))

        viewModel.sendIntent(ChordStudioIntent.OnClickShowTechnique(ChordPattern.SWING))
        assertTrue(isSounding)

        viewModel.sendIntent(ChordStudioIntent.OnClickSample(varied.copy(variation = varied.variation + ChordPattern.CANON)))
        viewModel.sendIntent(ChordStudioIntent.OnClickShowTechnique(ChordPattern.SWING))
        assertFalse(isSounding)
    }

    @Test
    fun `저장한 것은 빠르기와 소리와 음표가 마지막에 들은 그대로고, 곡으로 만드는 일을 맡기면 화면을 닫는다`() = runTest(dispatcher) {
        val varied = ChordSample.Varied(
            ChordProgression(ChordKind.MAJOR),
            ChordVariation(pattern = ChordPattern.ALEATORIC, tempo = ChordTempo.FAST),
        )
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnSelectInstrument(MelodyInstrument.BASS))
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(varied))

        viewModel.sendIntent(ChordStudioIntent.OnClickSave(varied))
        viewModel.sendIntent(ChordStudioIntent.OnConfirmSave("이름"))

        assertEquals(listOf(playedScore), createdScores)
        assertEquals(listOf(PROJECT_ID to "이름"), startedSaves)
        // 맡긴 일이 끝나기 전에 음악 만들기 탭에서 또 저장하지 못한다.
        assertEquals(setOf(PROJECT_ID), savingProjectIds)
        viewModel.eventFlow.first { it == ChordStudioEvent.NavigateToBack }
    }

    @Test
    fun `음표를 직접 고치러 가면 들은 그대로 프로젝트만 만들어 연다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(major))
        viewModel.sendIntent(ChordStudioIntent.OnClickSave(major))

        viewModel.sendIntent(ChordStudioIntent.OnClickEditNotes("이름"))

        assertEquals(ChordStudioEvent.NavigateToMelodyEdit(PROJECT_ID), viewModel.eventFlow.first())
        assertEquals(listOf(playedScore), createdScores)
        assertTrue(startedSaves.isEmpty())
    }

    @Test
    fun `이름을 정하고 잇달아 눌러도 프로젝트와 곡은 하나만 생긴다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnClickSave(major))

        repeat(2) { viewModel.sendIntent(ChordStudioIntent.OnConfirmSave("이름")) }
        viewModel.sendIntent(ChordStudioIntent.OnClickEditNotes("이름"))

        assertEquals(1, createdScores.size)
        assertEquals(1, startedSaves.size)
    }

    @Test
    fun `프로젝트를 만들지 못하면 만들던 것을 둔 채 알린다`() = runTest(dispatcher) {
        creation = Result.failure(IllegalStateException())
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        val making = checkNotNull(viewModel.uiState.value.made)
        viewModel.sendIntent(ChordStudioIntent.OnClickSave(making))

        viewModel.sendIntent(ChordStudioIntent.OnConfirmSave("이름"))

        assertTrue(viewModel.eventFlow.first() is ChordStudioEvent.ShowToast)
        assertTrue(startedSaves.isEmpty())
        assertEquals(making, viewModel.uiState.value.made)
    }

    @Test
    fun `곡으로 만드는 일을 맡기지 못하면 프로젝트를 남기고, 거기서 다시 저장할 수 있게 풀어 둔다`() = runTest(dispatcher) {
        start = Result.failure(IllegalStateException())
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnClickSave(major))

        viewModel.sendIntent(ChordStudioIntent.OnConfirmSave("이름"))

        assertEquals(1, createdScores.size)
        assertTrue(savingProjectIds.isEmpty())
        // 여기 남으면 다시 눌러 프로젝트가 둘 생긴다.
        viewModel.eventFlow.first { it == ChordStudioEvent.NavigateToBack }
    }

    /** 마디마다 음이 하나씩 있는 3박 곡의 세 번째 마디. */
    private val song = MelodyScore(beatsPerBar = 3)
    private val bar = song.ticksPerBar
    private val bass = MelodyNoteLayer(MelodyInstrument.BASS, List(8) { MelodyNote(it * bar, bar, midi = 40) })
    private val placement = ChordPlacement(song.copy(layers = listOf(bass)), layerIndex = null, startTick = 2 * bar)

    private fun openedViewModel(placement: ChordPlacement = this.placement, link: Int? = null) = viewModel().apply {
        sendIntent(ChordStudioIntent.OnOpenPlacement(placement, link, pcmOf = { null }))
    }

    @Test
    fun `만들던 곡에서 열면 붙일 자리부터 곡과 함께 들려주고 화음이 끝나는 마디에서 멈춘다`() {
        val viewModel = openedViewModel()

        viewModel.sendIntent(ChordStudioIntent.OnClickSample(major))

        val score = checkNotNull(playedScore)
        assertEquals(score.msOf(placement.startTick), positionMs)
        assertTrue((score.layers.first() as MelodyNoteLayer).notes.any { it.startTick == placement.startTick })

        positionMs = score.msOf(placement.startTick + bar)
        dispatcher.scheduler.advanceTimeBy(1_000)
        assertFalse(isSounding)
        assertNull(viewModel.uiState.value.sounding)
    }

    @Test
    fun `만들던 곡에서는 이은 화음의 뒤쪽을 그 화음이 놓일 마디에서 들려준다`() {
        val viewModel = openedViewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        repeat(2) { viewModel.sendIntent(ChordStudioIntent.OnClickLink(viewModel.uiState.value.nextChords.matching.first())) }

        viewModel.sendIntent(ChordStudioIntent.OnClickSample(checkNotNull(viewModel.uiState.value.progression).sampleAt(2)))

        assertEquals(1, viewModel.uiState.value.soundingLink)
        assertEquals(placement.score.msOf(placement.startTick + bar), positionMs)
    }

    private fun precedingOf(root: PitchLetter) = listOf(Chord(PitchName(root), ChordKind.MAJOR))

    private fun ChordStudioViewModel.linkFirst() =
        sendIntent(ChordStudioIntent.OnClickLink(uiState.value.nextChords.matching.first()))

    @Test
    fun `앞 화음을 알면 그 마디부터 이어서 들려주고, 그동안은 고르는 화음을 짚지 않는다`() {
        val viewModel = openedViewModel(placement.copy(preceding = precedingOf(PitchLetter.C)))

        viewModel.sendIntent(ChordStudioIntent.OnClickSample(checkNotNull(viewModel.uiState.value.firstSample)))
        assertEquals(placement.score.msOf(placement.startTick - bar), positionMs)
        assertNull(viewModel.uiState.value.soundingLink)

        positionMs = placement.score.msOf(placement.startTick)
        dispatcher.scheduler.advanceTimeBy(1_000)
        assertEquals(0, viewModel.uiState.value.soundingLink)
    }

    @Test
    fun `앞 화음이 있는 자리에서는 화음부터, 아니면 멜로디가 있어도 테마부터 고르게 한다`() {
        val melody = MelodyNoteLayer(MelodyInstrument.LEAD, List(8) { MelodyNote(it * bar, bar, midi = 72 + it % 3) })
        mapOf(
            placement to StartingPoint.THEME,
            placement.copy(preceding = precedingOf(PitchLetter.C)) to StartingPoint.CHORD,
            placement.copy(score = song.copy(layers = listOf(bass, melody))) to StartingPoint.THEME,
        ).forEach { (placement, startingPoint) ->
            assertEquals(startingPoint, openedViewModel(placement).uiState.value.startingPoint)
        }
    }

    @Test
    fun `앞 화음에 이은 테마는 이을 때까지 앞 마디부터 들려주고, 변주할 때는 바꾼 것부터 들려준다`() {
        val viewModel = openedViewModel(placement.copy(preceding = precedingOf(PitchLetter.C)))
        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(SongTheme.RAINY_WINDOW))
        fun listen() = viewModel.sendIntent(ChordStudioIntent.OnClickSample(checkNotNull(viewModel.uiState.value.varied)))

        listen()
        assertEquals(placement.score.msOf(placement.startTick - bar), positionMs)
        positionMs = 0
        viewModel.sendIntent(ChordStudioIntent.OnSelectLink(0))
        assertEquals(placement.score.msOf(placement.startTick - bar), positionMs)

        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.VARYING))
        listen()
        assertEquals(placement.score.msOf(placement.startTick), positionMs)
    }

    @Test
    fun `앞 화음을 알면 고르는 자리에서 바로 잇고, 붙인 뒤에는 다시 이어질 화음부터 고른다`() {
        val viewModel = openedViewModel(placement.copy(preceding = precedingOf(PitchLetter.C)))

        viewModel.linkFirst()
        val linked = checkNotNull(viewModel.uiState.value.progression)
        assertEquals(Stage.LINKING, viewModel.uiState.value.stage)
        assertEquals(precedingOf(PitchLetter.C), linked.preceding)

        viewModel.sendIntent(ChordStudioIntent.OnClickPaste(ChordSample.Linked(linked)))
        assertEquals(Stage.CHOOSING, viewModel.uiState.value.stage)
        assertEquals(linked, viewModel.uiState.value.progression)
    }

    @Test
    fun `다른 자리에서 열거나 되돌려도 이은 화음은 남고 그 자리의 앞 화음에 이어진다`() {
        val viewModel = openedViewModel(placement.copy(preceding = precedingOf(PitchLetter.C)))
        repeat(2) { viewModel.linkFirst() }
        val chords = checkNotNull(viewModel.uiState.value.progression).chords

        val elsewhere = placement.copy(startTick = 4 * bar, preceding = precedingOf(PitchLetter.G))
        viewModel.sendIntent(ChordStudioIntent.OnClosePlacement)
        viewModel.sendIntent(ChordStudioIntent.OnOpenPlacement(elsewhere, pcmOf = { null }))
        assertEquals(elsewhere.preceding + chords, viewModel.uiState.value.progression?.allChords)

        viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
        assertEquals(elsewhere.preceding + chords.first(), viewModel.uiState.value.progression?.allChords)
    }

    /** 테마의 화음과 멜로디를 붙인 곡. */
    private val pasted = run {
        val theme = SongTheme.RAINY_WINDOW
        val chords = ChordSample.Varied(theme.flows.first().progression, ChordVariation(pattern = ChordPattern.UP_AND_DOWN), theme = theme)
        val sample = chords.copy(tune = recommendTunes(chords, placement, theme.feeling, count = 1).first())
        placement.place(performChords(sample, ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD, placement = placement))
    }

    /** 거기서 그 화음을 다시 연 자리와, 그 바로 뒤. */
    private val reopened = pasted.performance.score.run { reopening(chordSections.single()) }
    private val afterPasted = pasted.performance.score.run { chordPlacementAt(this, msOf(pasted.endTick), openedLayerIndex = null) }

    @Test
    fun `앞에 붙여 둔 곡은 들려준 그대로 그 테마와 조, 변주, 멜로디로 이어지고, 되돌리면 손에 들었던 곡이 돌아온다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnChooseTheme(SongTheme.LAST_BATTLE))
        viewModel.sendIntent(ChordStudioIntent.OnOpenPlacement(afterPasted, pcmOf = { null }))
        val held = viewModel.uiState.value.varied
        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING))
        val next = viewModel.uiState.value.nextChords.matching.first()

        viewModel.sendIntent(ChordStudioIntent.OnClickNext(next))
        val heard = viewModel.uiState.value.sounding?.sample
        assertEquals(checkNotNull(playedScore).msOf(afterPasted.startTick - bar), positionMs)
        viewModel.sendIntent(ChordStudioIntent.OnClickLink(next))

        assertTrue(isSounding)
        assertEquals(heard, viewModel.uiState.value.varied)
        val song = checkNotNull(reopened.section).song
        assertEquals(song.theme to song.variation, viewModel.uiState.value.run { theme to variation })
        assertEquals(song.progression.tonality, viewModel.uiState.value.progression?.tonality)
        assertNotNull(viewModel.uiState.value.sung)

        viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
        assertEquals(held, viewModel.uiState.value.varied)
    }

    @Test
    fun `만들던 곡의 앞 화음 뒤에서도 넷을 앞 마디부터 끝까지 들려주고, 들은 그대로 이어진다`() {
        listOf(afterPasted, placement.copy(preceding = precedingOf(PitchLetter.C))).forEach { opened ->
            val viewModel = openedViewModel(opened)
            viewModel.sendIntent(ChordStudioIntent.OnSelectChoosingWay(ChoosingWay.PHRASE))
            val phrase = viewModel.uiState.value.phrases.first()

            viewModel.sendIntent(ChordStudioIntent.OnClickPhrase(phrase))
            val score = checkNotNull(playedScore)
            assertEquals(score.msOf(opened.startTick - bar), positionMs)
            positionMs = score.endMs - 1
            dispatcher.scheduler.advanceTimeBy(1_000)
            assertEquals(phrase.links.lastIndex, viewModel.uiState.value.soundingLink)

            viewModel.sendIntent(ChordStudioIntent.OnLinkPhrase(phrase))
            assertTrue(isSounding)
            assertEquals(Stage.LINKING, viewModel.uiState.value.stage)
            assertEquals(phrase.links, viewModel.uiState.value.progression?.links)
        }
    }

    @Test
    fun `붙인 화음을 다시 열면 붙일 때 만든 그대로 누른 화음을 고르고, 소리는 내지 않는다`() {
        val state = openedViewModel(reopened, link = 2).uiState.value

        assertEquals(reopened.section?.song, state.varied)
        assertEquals(2, state.selectedLink)
        assertFalse(isSounding)
    }

    @Test
    fun `다시 연 화음은 화면이 새로 만들어져도 고치던 대로고, 나가거나 반영한 뒤에는 곡에 담긴 것부터 펼친다`() {
        listOf<(ChordStudioViewModel) -> ChordStudioIntent>(
            { ChordStudioIntent.OnClosePlacement },
            { ChordStudioIntent.OnClickPaste(checkNotNull(it.uiState.value.varied)) },
        ).forEach { leave ->
            val viewModel = openedViewModel(reopened, link = 2)
            fun open() = viewModel.sendIntent(ChordStudioIntent.OnOpenPlacement(reopened, link = 2, pcmOf = { null }))
            viewModel.sendIntent(ChordStudioIntent.OnInsertLink)
            val edited = viewModel.uiState.value.varied
            assertNotEquals(reopened.section?.song, edited)

            open()
            assertEquals(edited, viewModel.uiState.value.varied)

            viewModel.sendIntent(leave(viewModel))
            open()
            assertEquals(reopened.section?.song, viewModel.uiState.value.varied)
        }
    }

    @Test
    fun `다시 연 화음을 되돌리면 이번에 고친 것까지만 돌아간다`() {
        val viewModel = openedViewModel(reopened, link = 2)
        viewModel.sendIntent(ChordStudioIntent.OnInsertLink)
        viewModel.sendIntent(ChordStudioIntent.OnClickFlip)
        viewModel.sendIntent(ChordStudioIntent.OnClosePlacement)
        viewModel.sendIntent(ChordStudioIntent.OnOpenPlacement(reopened, link = 2, pcmOf = { null }))

        viewModel.sendIntent(ChordStudioIntent.OnRemoveLink)
        viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
        viewModel.sendIntent(ChordStudioIntent.OnClickFlip)
        viewModel.sendIntent(ChordStudioIntent.OnClickUndoTune)
        viewModel.sendIntent(ChordStudioIntent.OnSelectDynamics(ChordDynamics.LOUD))
        viewModel.sendIntent(ChordStudioIntent.OnClickUndoVariation)

        assertEquals(reopened.section?.song, viewModel.uiState.value.varied)
        assertEquals(List(3) { false }, viewModel.uiState.value.run { listOf(canUndo, canUndoVariation, canUndoTune) })
    }

    @Test
    fun `앞 화음에 이었던 흐름을 곡의 맨 앞으로 옮겨 놓았으면 맨 앞부터 들려준다`() {
        val linked = ChordSample.Linked(ChordProgression(ChordKind.MAJOR).after(precedingOf(PitchLetter.C)))
        val score = performChords(linked, ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD).score
        val viewModel = openedViewModel(score.reopening(score.chordSections.single()))

        viewModel.sendIntent(ChordStudioIntent.OnClickSample(checkNotNull(viewModel.uiState.value.varied)))

        assertEquals(0, positionMs)
    }

    @Test
    fun `꺼 두거나 소리를 줄여 둔 레이어의 화음도 고르는 동안에는 들리고, 다른 레이어는 조용하다`() {
        listOf<(MelodyNoteLayer) -> MelodyNoteLayer>({ it.copy(isMuted = true) }, { it.copy(volume = 0f) }).forEach { silence ->
            val silenced = reopened.score.copy(layers = reopened.score.layers.map { silence(it as MelodyNoteLayer) })
            val viewModel = openedViewModel(reopened.copy(score = silenced))

            viewModel.sendIntent(ChordStudioIntent.OnClickSample(checkNotNull(viewModel.uiState.value.varied)))

            val heard = checkNotNull(playedScore).layers.filterNot { it.isMuted || it.volume == 0f }
            assertEquals(checkNotNull(playedScore).layers.drop(1), heard)
        }
    }

    @Test
    fun `우연에 맡기는 변주도 마지막에 들은 그대로 붙인다`() = runTest(dispatcher) {
        val viewModel = openedViewModel()
        val varied = ChordSample.Varied(ChordProgression(ChordKind.MAJOR), ChordVariation(pattern = ChordPattern.ALEATORIC))
        repeat(2) {
            viewModel.sendIntent(ChordStudioIntent.OnStop)
            viewModel.sendIntent(ChordStudioIntent.OnClickSample(varied))
        }
        val heard = playedScore?.layers?.drop(1)

        viewModel.sendIntent(ChordStudioIntent.OnClickPaste(varied))

        val pasted = (viewModel.eventFlow.first() as ChordStudioEvent.Paste).chords
        assertEquals(heard, placement.place(pasted).performance.score.layers.drop(1))
        assertFalse(isSounding)
    }

    @Test
    fun `새 레이어를 더 만들 수 없으면 빈 마디에 다 들어가는 화음만 붙이고, 아니면 고르던 것을 둔 채 알린다`() = runTest(dispatcher) {
        val hasOneEmptyBar = bass.copy(notes = bass.notes.filterNot { it.startTick == placement.startTick })
        val full = song.copy(layers = List(MelodyScore.MAX_LAYER_COUNT) { hasOneEmptyBar })
        val viewModel = openedViewModel(placement.copy(score = full, layerIndex = 0, bassLayerIndex = 1))
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        viewModel.linkFirst()
        val twoBars = ChordSample.Linked(checkNotNull(viewModel.uiState.value.progression))

        viewModel.sendIntent(ChordStudioIntent.OnClickPaste(twoBars))
        assertTrue(viewModel.eventFlow.first() is ChordStudioEvent.ShowToast)
        assertEquals(Stage.LINKING, viewModel.uiState.value.stage)
        assertEquals(twoBars.progression, viewModel.uiState.value.progression)

        viewModel.sendIntent(ChordStudioIntent.OnClickPaste(major))
        assertTrue(viewModel.eventFlow.first() is ChordStudioEvent.Paste)
    }

    @Test
    fun `이어 붙일 레이어가 있으면 그 레이어의 소리로 들려준다`() {
        val arpeggio = bass.copy(instrument = MelodyInstrument.ARPEGGIO)
        val viewModel = openedViewModel(placement.copy(score = song.copy(layers = listOf(arpeggio)), layerIndex = 0))

        viewModel.sendIntent(ChordStudioIntent.OnClickSample(major))

        val instruments = playedScore?.layers?.map { (it as MelodyNoteLayer).instrument }?.toSet()
        assertEquals(setOf(MelodyInstrument.ARPEGGIO, MelodyInstrument.BASS), instruments)
    }

    /** 이은 화음에 권하는 멜로디 가운데 첫째를 고른다. */
    private fun ChordStudioViewModel.chooseTune() {
        sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING_TUNE))
        sendIntent(ChordStudioIntent.OnChooseTune(uiState.value.tunes.first()))
    }

    private val fourChords = SongTheme.RAINY_WINDOW.flows.first().progression

    private fun ChordStudioViewModel.startWithTune() {
        sendIntent(ChordStudioIntent.OnStartLinking(fourChords))
        chooseTune()
    }

    @Test
    fun `느낌을 고르지 않으면 첫 화음의 느낌으로 멜로디를 권한다`() {
        val dreamy = ChordProgression(ChordKind.entries.first { it.impression.feelings.first() == ChordFeeling.DREAMY })
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(dreamy))
        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING_TUNE))
        val inherited = viewModel.uiState.value.tunes

        viewModel.sendIntent(ChordStudioIntent.OnSelectFeeling(ChordFeeling.SCARY))
        assertNotEquals(inherited, viewModel.uiState.value.tunes)

        viewModel.sendIntent(ChordStudioIntent.OnSelectFeeling(ChordFeeling.DREAMY))
        assertEquals(inherited, viewModel.uiState.value.tunes)
    }

    @Test
    fun `멜로디를 더 보면 권하던 것은 그대로 두고 뒤에 잇는다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(fourChords))
        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING_TUNE))
        val first = viewModel.uiState.value.tunes

        viewModel.sendIntent(ChordStudioIntent.OnClickMoreTunes)

        val more = viewModel.uiState.value.tunes
        assertTrue(more.size > first.size)
        assertEquals(first, more.take(first.size))
    }

    @Test
    fun `고른 멜로디는 들은 그대로 저장한다`() {
        val viewModel = viewModel()
        viewModel.startWithTune()
        val sung = checkNotNull(viewModel.uiState.value.sung)

        viewModel.sendIntent(ChordStudioIntent.OnClickSave(checkNotNull(viewModel.uiState.value.made)))
        viewModel.sendIntent(ChordStudioIntent.OnConfirmSave("이름"))

        assertEquals(listOf(playedScore), createdScores)
        assertTrue(createdScores.single().layers.any { it is MelodyNoteLayer && it.notes == sung.notes })
    }

    @Test
    fun `고른 멜로디를 들은 그대로 붙이고, 붙인 뒤에는 새로 고르되 되돌릴 수 있다`() = runTest(dispatcher) {
        val viewModel = openedViewModel()
        viewModel.startWithTune()
        val (tune, sung) = viewModel.uiState.value.run { tune to checkNotNull(sung) }
        val heard = playedScore?.layers?.drop(1)

        viewModel.sendIntent(ChordStudioIntent.OnClickPaste(checkNotNull(viewModel.uiState.value.varied)))

        val pasted = (viewModel.eventFlow.first() as ChordStudioEvent.Paste).chords
        assertEquals(heard, placement.place(pasted).performance.score.layers.drop(1))
        assertTrue(pasted.score.layers.any { it is MelodyNoteLayer && it.notes == sung.notes })
        assertNull(viewModel.uiState.value.tune)

        viewModel.sendIntent(ChordStudioIntent.OnClickUndoTune)
        assertEquals(tune, viewModel.uiState.value.tune)
    }

    @Test
    fun `멜로디를 다듬다가 멜로디가 있는 자리에서 다시 열면 얹어 둔 멜로디를 빼 두고 변주로 돌아간다`() {
        val viewModel = openedViewModel()
        viewModel.startWithTune()
        val tune = viewModel.uiState.value.tune
        val melody = MelodyNoteLayer(MelodyInstrument.LEAD, List(8) { MelodyNote(it * bar, bar, midi = 72 + it % 3) })
        val withMelody = placement.copy(score = song.copy(layers = listOf(bass, melody)))

        viewModel.sendIntent(ChordStudioIntent.OnOpenPlacement(withMelody, pcmOf = { null }))
        assertNull(viewModel.uiState.value.varied?.tune)
        assertEquals(Stage.VARYING, viewModel.uiState.value.stage)

        viewModel.sendIntent(ChordStudioIntent.OnOpenPlacement(placement, pcmOf = { null }))
        assertEquals(tune, viewModel.uiState.value.varied?.tune)
    }

    @Test
    fun `멜로디를 고르다가 다른 자리에서 다시 열면 거기 멜로디에 이어질 것을 새로 권한다`() {
        val sung = MelodyNoteLayer(MelodyInstrument.LEAD, List(2) { MelodyNote(it * bar, bar, midi = 80) })
        val afterMelody = placement.copy(score = song.copy(layers = listOf(bass, sung)), tuneLayerIndex = 1)
        fun choosingAt(placement: ChordPlacement) = openedViewModel(placement).apply {
            sendIntent(ChordStudioIntent.OnStartLinking(fourChords))
            sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING_TUNE))
        }
        val viewModel = choosingAt(placement)

        viewModel.sendIntent(ChordStudioIntent.OnOpenPlacement(afterMelody, pcmOf = { null }))

        assertEquals(choosingAt(afterMelody).uiState.value.tunes, viewModel.uiState.value.tunes)
    }

    @Test
    fun `화음을 더 잇거나 변주를 바꿔도 고른 멜로디는 남는다`() {
        val viewModel = viewModel()
        viewModel.startWithTune()
        val tune = viewModel.uiState.value.tune

        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.LINKING))
        viewModel.linkFirst()
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ScaleChange(Scale.DORIAN)))

        assertEquals(tune, viewModel.uiState.value.varied?.tune)
    }

    @Test
    fun `멜로디를 고르고 고치고 뺀 것을 하나씩 되돌리고 다시 한다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(fourChords))
        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING_TUNE))
        val steps = mutableListOf(viewModel.uiState.value.tune)
        fun change(intent: ChordStudioIntent) {
            viewModel.sendIntent(intent)
            steps += viewModel.uiState.value.tune
        }
        change(ChordStudioIntent.OnChooseTune(viewModel.uiState.value.tunes.first()))
        change(ChordStudioIntent.OnSelectRhythm(TuneRhythm.entries.first { it != viewModel.uiState.value.tune?.rhythm }))
        change(viewModel.skeletonMove())
        change(ChordStudioIntent.OnRemoveTune)
        assertEquals(steps.size - 1, steps.toSet().size)

        fun assertShown(step: Tune?) {
            assertEquals(step, viewModel.uiState.value.tune)
            assertEquals(if (step == null) Stage.CHOOSING_TUNE else Stage.EDITING_TUNE, viewModel.uiState.value.stage)
        }
        steps.dropLast(1).reversed().forEach { step ->
            viewModel.sendIntent(ChordStudioIntent.OnClickUndoTune)
            assertShown(step)
        }
        assertFalse(viewModel.uiState.value.canUndoTune)

        steps.drop(1).forEach { step ->
            viewModel.sendIntent(ChordStudioIntent.OnClickRedoTune)
            assertShown(step)
        }
        assertFalse(viewModel.uiState.value.canRedoTune)
    }

    /** 첫 마디를 골라 뼈대 음을 갈 수 있는 쪽으로 하나 옮긴다. */
    private fun ChordStudioViewModel.skeletonMove(): ChordStudioIntent {
        sendIntent(ChordStudioIntent.OnSelectBar(0))
        val note = checkNotNull(uiState.value.sung).skeleton.first()
        return ChordStudioIntent.OnMoveSkeleton(steps = if (note.midi < note.choices.last()) 1 else -1)
    }

    @Test
    fun `마디는 눌러야 골라지고, 풀거나 다른 단계에 다녀오면 멜로디를 통째로 바꾸는 데서 시작한다`() {
        val viewModel = themedViewModel()
        fun selectedBar() = viewModel.uiState.value.selectedBar
        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.EDITING_TUNE))
        assertNull(selectedBar())

        viewModel.sendIntent(ChordStudioIntent.OnSelectBar(2))
        assertEquals(2, selectedBar())
        viewModel.sendIntent(ChordStudioIntent.OnSelectBar(null))
        assertNull(selectedBar())

        viewModel.sendIntent(ChordStudioIntent.OnSelectBar(2))
        listOf(Stage.VARYING, Stage.EDITING_TUNE).forEach { viewModel.sendIntent(ChordStudioIntent.OnChangeStage(it)) }
        assertNull(selectedBar())

        viewModel.sendIntent(ChordStudioIntent.OnSelectBar(2))
        viewModel.sendIntent(ChordStudioIntent.OnOpenPlacement(emptyPlace, pcmOf = { null }))
        assertEquals(Stage.EDITING_TUNE, viewModel.uiState.value.stage)
        assertNull(selectedBar())
    }

    @Test
    fun `고른 굴곡을 다시 눌러도 옮겨 둔 뼈대 음은 그대로고, 다른 굴곡을 고르면 뼈대를 새로 그린다`() {
        val viewModel = viewModel()
        viewModel.startWithTune()
        viewModel.sendIntent(viewModel.skeletonMove())
        val moved = checkNotNull(viewModel.uiState.value.tune)

        viewModel.sendIntent(ChordStudioIntent.OnSelectContour(moved.contour))
        assertEquals(moved, viewModel.uiState.value.tune)

        viewModel.sendIntent(ChordStudioIntent.OnSelectContour(TuneContour.entries.first { it != moved.contour }))
        assertNotEquals(moved.skeleton, viewModel.uiState.value.tune?.skeleton)
    }

    @Test
    fun `더 이은 뒤 고른 짜임을 다시 눌러도 부르던 그대로고, 다른 짜임을 고르면 뼈대는 두고 지금 길이로 다시 짠다`() {
        val viewModel = themedViewModel()
        viewModel.sendIntent(ChordStudioIntent.OnLinkPhrase(viewModel.uiState.value.phrases.first()))
        val tune = checkNotNull(viewModel.uiState.value.tune)
        val skeleton = checkNotNull(viewModel.uiState.value.sung).skeleton

        viewModel.sendIntent(ChordStudioIntent.OnSelectForm(tune.form))
        assertEquals(tune, viewModel.uiState.value.tune)

        viewModel.sendIntent(ChordStudioIntent.OnSelectForm(TuneForm.entries.first { it != tune.form }))
        assertEquals(skeleton.map { it.midi }, viewModel.uiState.value.tune?.skeleton)
        assertEquals(skeleton.size, viewModel.uiState.value.tune?.formBars)
    }

    @Test
    fun `뼈대만 부르던 멜로디도 리듬을 고르면 그 리듬이 들린다`() {
        val viewModel = viewModel()
        viewModel.startWithTune()
        viewModel.sendIntent(ChordStudioIntent.OnSelectOrnament(TuneOrnament.SKELETON_ONLY))

        viewModel.sendIntent(ChordStudioIntent.OnSelectRhythm(TuneRhythm.RUN))

        assertNotEquals(TuneOrnament.SKELETON_ONLY, viewModel.uiState.value.tune?.ornament)
    }

    @Test
    fun `마디를 누르면 그 마디부터 두 마디만 들려주고 울리는 마디를 짚는다`() {
        mapOf(viewModel() to 0, openedViewModel() to placement.startTick).forEach { (viewModel, startTick) ->
            viewModel.startWithTune()
            val skeleton = checkNotNull(viewModel.uiState.value.sung).skeleton

            viewModel.sendIntent(ChordStudioIntent.OnSelectBar(1))
            val score = checkNotNull(playedScore)
            fun startMsOf(bar: Int) = score.msOf(startTick + skeleton[bar].startTick)
            assertEquals(startMsOf(1), positionMs)
            assertEquals(1, viewModel.uiState.value.sounding?.bar)

            positionMs = startMsOf(2)
            dispatcher.scheduler.advanceTimeBy(1_000)
            assertEquals(2, viewModel.uiState.value.sounding?.bar)

            positionMs = startMsOf(3)
            dispatcher.scheduler.advanceTimeBy(1_000)
            assertFalse(isSounding)
            assertNull(viewModel.uiState.value.sounding)
        }
    }

    private fun scoreOf(sample: ChordSample, viewModel: ChordStudioViewModel) =
        performChords(sample, ChordPattern.BLOCK, viewModel.uiState.value.instrument).score

    /** 빈 곡의 처음. */
    private val emptyPlace = chordPlacementAt(MelodyScore(), positionMs = 0, openedLayerIndex = null)

    /** 테마를 고른 그대로 한 곡으로 펼치러 간다. */
    private fun ChordStudioViewModel.startArranging() {
        sendIntent(ChordStudioIntent.OnChooseTheme(SongTheme.RAINY_WINDOW))
        sendIntent(ChordStudioIntent.OnChangeStage(Stage.ARRANGING))
    }

    /** 들려준 곡에서 [part] 번째 구간이 시작하는 때. */
    private fun startOf(part: Int): Long = checkNotNull(playedScore).run { msOf(chordSections[part].startTick) }

    @Test
    fun `구간을 누르면 거기서부터 이어 들려주며 울리는 구간을 짚고, 지금 울리는 구간을 누를 때만 멈춘다`() {
        listOf(viewModel(), openedViewModel(emptyPlace)).forEach { viewModel ->
            viewModel.startArranging()

            viewModel.sendIntent(ChordStudioIntent.OnClickPart(1))
            assertEquals(startOf(1), positionMs)
            assertEquals(1, viewModel.uiState.value.soundingPart)

            positionMs = startOf(2)
            dispatcher.scheduler.advanceTimeBy(1_000)
            assertEquals(2, viewModel.uiState.value.soundingPart)

            viewModel.sendIntent(ChordStudioIntent.OnClickPart(1))
            assertTrue(isSounding)
            assertEquals(startOf(1), positionMs)

            viewModel.sendIntent(ChordStudioIntent.OnClickPart(1))
            assertFalse(isSounding)
        }
    }

    @Test
    fun `펼친 곡은 멈춘 자리부터 잇고, 끝까지 들었거나 모양을 바꾸면 처음부터 들려준다`() {
        listOf(viewModel(), openedViewModel(emptyPlace)).forEach { viewModel ->
            viewModel.startArranging()
            viewModel.sendIntent(ChordStudioIntent.OnClickSongPlayPause)
            assertEquals(startOf(0), positionMs)

            val stoppedAt = startOf(2) + 500
            positionMs = stoppedAt
            dispatcher.scheduler.advanceTimeBy(1_000)
            viewModel.sendIntent(ChordStudioIntent.OnClickSongPlayPause)
            assertFalse(isSounding)

            viewModel.sendIntent(ChordStudioIntent.OnClickSongPlayPause)
            assertEquals(stoppedAt, positionMs)
            assertEquals(2, viewModel.uiState.value.soundingPart)

            isSounding = false
            dispatcher.scheduler.advanceTimeBy(1_000)
            viewModel.sendIntent(ChordStudioIntent.OnClickSongPlayPause)
            assertEquals(startOf(0), positionMs)

            positionMs = stoppedAt
            dispatcher.scheduler.advanceTimeBy(1_000)
            viewModel.sendIntent(ChordStudioIntent.OnSelectSongForm(SongForm.TERNARY))
            viewModel.sendIntent(ChordStudioIntent.OnClickSongPlayPause)
            assertEquals(startOf(0), positionMs)
        }
    }

    @Test
    fun `듣는 자리를 끄는 동안에는 소리를 멈췄다가 놓은 자리부터 잇고, 멈춰 있었으면 자리만 옮긴다`() {
        val viewModel = viewModel()
        viewModel.startArranging()
        viewModel.sendIntent(ChordStudioIntent.OnClickSongPlayPause)
        val target = startOf(1).milliseconds

        listOf(target / 2, target).forEach { viewModel.sendIntent(ChordStudioIntent.OnSeekSong(it)) }
        assertFalse(isSounding)
        viewModel.sendIntent(ChordStudioIntent.OnFinishSeekSong)
        assertTrue(isSounding)
        assertEquals(target.inWholeMilliseconds, positionMs)

        viewModel.sendIntent(ChordStudioIntent.OnClickSongPlayPause)
        viewModel.sendIntent(ChordStudioIntent.OnSeekSong(target / 2))
        viewModel.sendIntent(ChordStudioIntent.OnFinishSeekSong)
        assertFalse(isSounding)
        assertEquals(target / 2, viewModel.songPosition.value)
    }

    @Test
    fun `끌다가 화면을 벗어나면 손을 떼어도 다시 울리지 않는다`() {
        val viewModel = viewModel()
        viewModel.startArranging()
        viewModel.sendIntent(ChordStudioIntent.OnClickSongPlayPause)
        viewModel.sendIntent(ChordStudioIntent.OnSeekSong(1_000.milliseconds))

        viewModel.sendIntent(ChordStudioIntent.OnStop)
        viewModel.sendIntent(ChordStudioIntent.OnFinishSeekSong)

        assertFalse(isSounding)
    }

    @Test
    fun `우연에 맡긴 곡도 넘겨 듣는 동안에는 음이 바뀌지 않는다`() {
        val viewModel = viewModel()
        viewModel.startArranging()
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ChordPattern.ALEATORIC))
        viewModel.sendIntent(ChordStudioIntent.OnClickPart(0))
        val heard = playedScore

        viewModel.sendIntent(ChordStudioIntent.OnSeekSong(3_000.milliseconds))
        viewModel.sendIntent(ChordStudioIntent.OnFinishSeekSong)

        assertEquals(heard, playedScore)
    }

    @Test
    fun `벗어날 흐름을 고르면 그 흐름 위에서 부르는 첫 구간부터 들려주고, 모양을 바꿔도 고른 흐름은 남는다`() {
        val viewModel = viewModel()
        viewModel.startArranging()
        val chosen = viewModel.uiState.value.contrasts[1]

        viewModel.sendIntent(ChordStudioIntent.OnSelectContrast(chosen.flow))
        assertEquals(startOf(2), positionMs)
        assertEquals(chosen.progression, checkNotNull(playedScore).chordSections[2].song.progression)

        viewModel.sendIntent(ChordStudioIntent.OnSelectSongForm(SongForm.RONDO))
        assertEquals(chosen, viewModel.uiState.value.contrast)
    }

    @Test
    fun `펼친 곡은 뒤쪽 구간부터 들었어도 처음부터 끝까지 들은 그대로 저장한다`() {
        val viewModel = viewModel()
        viewModel.startArranging()
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ChordPattern.ALEATORIC))
        repeat(2) { viewModel.sendIntent(ChordStudioIntent.OnClickPart(it + 1)) }

        viewModel.sendIntent(ChordStudioIntent.OnClickSave(checkNotNull(viewModel.uiState.value.made)))
        viewModel.sendIntent(ChordStudioIntent.OnConfirmSave("이름"))

        assertEquals(listOf(playedScore), createdScores)
        assertEquals(viewModel.uiState.value.arranged?.parts?.map { it.song }, createdScores.single().chordSections.map { it.song })
    }

    @Test
    fun `펼친 곡을 들은 그대로 붙이고, 붙인 뒤에는 이어질 것부터 새로 고른다`() = runTest(dispatcher) {
        val viewModel = openedViewModel(emptyPlace)
        viewModel.startArranging()
        viewModel.sendIntent(ChordStudioIntent.OnClickPart(0))

        viewModel.sendIntent(ChordStudioIntent.OnClickPaste(checkNotNull(viewModel.uiState.value.arranged)))

        val pasted = (viewModel.eventFlow.first() as ChordStudioEvent.Paste).chords
        assertEquals(playedScore, emptyPlace.place(pasted).performance.score)
        assertEquals(Stage.CHOOSING, viewModel.uiState.value.stage)
        assertNull(viewModel.uiState.value.tune)
    }

    @Test
    fun `펼치다가 고르던 자리로 나와도 저장할 것은 펼친 곡이고, 이어서 하면 펼치던 데로 돌아간다`() {
        val viewModel = viewModel()
        viewModel.startArranging()
        val arranged = checkNotNull(viewModel.uiState.value.arranged)

        repeat(2) { viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING)) }
        assertEquals(arranged, viewModel.uiState.value.made)

        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(viewModel.uiState.value.leftStage))
        assertEquals(Stage.ARRANGING, viewModel.uiState.value.stage)

        listOf(Stage.VARYING, Stage.CHOOSING).forEach { viewModel.sendIntent(ChordStudioIntent.OnChangeStage(it)) }
        assertEquals(viewModel.uiState.value.varied, viewModel.uiState.value.made)
    }

    @Test
    fun `멜로디를 얹기 전에는 펼치러 가지 않고 알린다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))

        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.ARRANGING))

        assertEquals(Stage.LINKING, viewModel.uiState.value.stage)
        assertTrue(viewModel.eventFlow.first() is ChordStudioEvent.ShowToast)
    }

    @Test
    fun `테마에서 시작한 곡은 다른 단계를 거치지 않고 바로 펼치고, 거기서 멜로디로 가도 권할 것이 있다`() {
        val viewModel = themedViewModel()

        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.ARRANGING))
        assertNotNull(viewModel.uiState.value.arranged)

        viewModel.sendIntent(ChordStudioIntent.OnChangeStage(Stage.CHOOSING_TUNE))
        assertTrue(viewModel.uiState.value.tunes.isNotEmpty())
    }

    @Test
    fun `붙인 토막은 곡의 맨 뒤에 있을 때만 펼치러 가고, 아니면 그대로 두고 알린다`() = runTest(dispatcher) {
        val song = checkNotNull(reopened.section).song
        val played = performChords(song, ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD, placement = afterPasted)
        val twice = afterPasted.place(played).performance.score
        val (first, last) = twice.chordSections.map { openedViewModel(twice.reopening(it)) }
        listOf(first, last).forEach {
            it.sendIntent(ChordStudioIntent.OnChangeStage(Stage.EDITING_TUNE))
            it.sendIntent(ChordStudioIntent.OnChangeStage(Stage.ARRANGING))
        }

        assertEquals(Stage.EDITING_TUNE, first.uiState.value.stage)
        assertTrue(first.eventFlow.first() is ChordStudioEvent.ShowToast)
        assertEquals(Stage.ARRANGING, last.uiState.value.stage)
    }

    @Test
    fun `펼치다가 뒤에 다른 소리가 있는 자리에서 다시 열면 다듬기로 돌아가고, 빈 자리면 그대로 펼친다`() {
        mapOf(placement to Stage.EDITING_TUNE, emptyPlace to Stage.ARRANGING).forEach { (elsewhere, stage) ->
            val viewModel = viewModel()
            viewModel.startArranging()

            viewModel.sendIntent(ChordStudioIntent.OnOpenPlacement(elsewhere, pcmOf = { null }))

            assertEquals(stage, viewModel.uiState.value.stage)
        }
    }

    private companion object {
        const val PROJECT_ID = 7
    }
}
