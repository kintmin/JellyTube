package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.chord_studio.rule.chords
import com.kintmin.domain.chord_studio.rule.example
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.chord_studio.rule.recommendChords
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
            isSounding = true
        }
        every { pause() } answers { isSounding = false }
    }
    private val playbackController = mockk<PlaybackController>(relaxed = true)

    private val major = ChordSample.Single(ChordKind.MAJOR)
    private val minor = ChordSample.Single(ChordKind.MINOR)

    private fun viewModel() = ChordStudioViewModel(melodyPlayer, playbackController)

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
        ).forEach { change ->
            val viewModel = viewModel()
            viewModel.sendIntent(ChordStudioIntent.OnClickSample(major))

            viewModel.sendIntent(change)

            assertFalse(isSounding)
        }
    }

    @Test
    fun `리듬이나 소리를 바꾸면 듣던 것을 바꾼 대로 다시 들려준다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(minor))

        viewModel.sendIntent(ChordStudioIntent.OnSelectPattern(ChordPattern.WALTZ))
        assertEquals(performChords(minor, ChordPattern.WALTZ, viewModel.uiState.value.instrument).score, playedScore)

        viewModel.sendIntent(ChordStudioIntent.OnSelectInstrument(MelodyInstrument.BASS))
        assertEquals(performChords(minor, ChordPattern.WALTZ, MelodyInstrument.BASS).score, playedScore)
    }

    @Test
    fun `맞는 화음이 없을 때 리듬을 바꾸면 바꿔 두기만 한다`() {
        val viewModel = viewModel()
        val feeling = ChordFeeling.entries.first { feeling -> ChordEra.entries.any { recommendChords(feeling, it).isEmpty() } }
        val era = ChordEra.entries.first { recommendChords(feeling, it).isEmpty() }
        viewModel.sendIntent(ChordStudioIntent.OnSelectFeeling(feeling))
        viewModel.sendIntent(ChordStudioIntent.OnSelectStyle(era))

        viewModel.sendIntent(ChordStudioIntent.OnSelectPattern(ChordPattern.WALTZ))

        assertFalse(isSounding)
        assertEquals(ChordPattern.WALTZ, viewModel.uiState.value.pattern)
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

        positionMs = performance.score.msOf(performance.cues[1].startTick)
        dispatcher.scheduler.advanceTimeBy(1_000)
        assertEquals(sample.chords[1], viewModel.uiState.value.chordToShow(sample))

        isSounding = false
        dispatcher.scheduler.advanceTimeBy(1_000)
        assertNull(viewModel.uiState.value.sounding)
        assertEquals(sample.chords.first(), viewModel.uiState.value.chordToShow(sample))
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
        viewModel.sendIntent(ChordStudioIntent.OnClickSample((start + heard).sampleAt(1)))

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
    fun `화음을 고를 때의 리듬은 변주를 고르기 전까지 이어진다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnSelectPattern(ChordPattern.WALTZ))
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        assertEquals(ChordPattern.WALTZ, viewModel.uiState.value.variation.pattern)

        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ChordPattern.SWING))
        viewModel.sendIntent(ChordStudioIntent.OnSelectPattern(ChordPattern.PULSE))

        assertEquals(ChordPattern.SWING, viewModel.uiState.value.variation.pattern)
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
    fun `예제를 변주하기 시작해도 잇던 화음과 고른 변주로 되돌릴 수 있다`() {
        val example = ChordGenre.JAZZ.example
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(ChordKind.MAJOR)))
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ScaleChange(Scale.DORIAN)))
        val mine = viewModel.uiState.value.varied

        viewModel.sendIntent(ChordStudioIntent.OnStartVarying(example))
        assertEquals(example, viewModel.uiState.value.varied)
        assertEquals(Stage.VARYING, viewModel.uiState.value.stage)

        viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
        assertEquals(mine, viewModel.uiState.value.varied)

        viewModel.sendIntent(ChordStudioIntent.OnClickRedo)
        assertEquals(example, viewModel.uiState.value.varied)
    }

    @Test
    fun `고쳐 둔 예제를 처음부터 다시 시작해도 고친 변주로 되돌릴 수 있다`() {
        val example = ChordGenre.JAZZ.example
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartVarying(example))
        viewModel.sendIntent(ChordStudioIntent.OnToggleTechnique(ScaleChange(Scale.DORIAN)))
        val edited = viewModel.uiState.value.varied

        viewModel.sendIntent(ChordStudioIntent.OnStartVarying(example))
        assertEquals(example, viewModel.uiState.value.varied)

        viewModel.sendIntent(ChordStudioIntent.OnClickUndo)
        assertEquals(edited, viewModel.uiState.value.varied)
    }

    @Test
    fun `예제를 듣고 나서 리듬을 바꾸면 화음을 그 리듬으로 들려준다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnSelectStyle(ChordGenre.JAZZ))
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(ChordGenre.JAZZ.example))

        viewModel.sendIntent(ChordStudioIntent.OnSelectPattern(ChordPattern.WALTZ))

        val first = ChordSample.Single(viewModel.uiState.value.chords.first())
        assertEquals(scoreOf(first, viewModel), playedScore)
    }

    @Test
    fun `고른 변주를 열면 지금 변주는 이어 들려주고 다른 것이 울리면 멈춘다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(ChordStudioIntent.OnStartVarying(ChordGenre.JAZZ.example))
        val varied = ChordGenre.JAZZ.example
        viewModel.sendIntent(ChordStudioIntent.OnClickSample(varied))

        viewModel.sendIntent(ChordStudioIntent.OnClickShowTechnique(ChordPattern.SWING))
        assertTrue(isSounding)

        viewModel.sendIntent(ChordStudioIntent.OnClickSample(varied.copy(variation = varied.variation + ChordPattern.CANON)))
        viewModel.sendIntent(ChordStudioIntent.OnClickShowTechnique(ChordPattern.SWING))
        assertFalse(isSounding)
    }

    private fun scoreOf(sample: ChordSample, viewModel: ChordStudioViewModel) =
        performChords(sample, viewModel.uiState.value.pattern, viewModel.uiState.value.instrument).score
}
