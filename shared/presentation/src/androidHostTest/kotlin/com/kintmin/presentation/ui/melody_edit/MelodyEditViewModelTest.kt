package com.kintmin.presentation.ui.melody_edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.navigation.toRoute
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.audio_edit.model.AudioWaveform
import com.kintmin.domain.audio_edit.usecase.ExtractAudioWaveformUseCase
import com.kintmin.domain.audio_edit.usecase.MeasureAudioDurationUseCase
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.NoteVariation
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.chord_studio.rule.replacing
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyMaterialSource
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyProject
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.model.MelodySound
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.domain.melody_studio.usecase.CreateMelodyAudioLayerUseCase
import com.kintmin.domain.melody_studio.usecase.FetchMelodyMaterialSourceFlowUseCase
import com.kintmin.domain.melody_studio.usecase.FetchMelodyProjectFlowUseCase
import com.kintmin.domain.melody_studio.usecase.FetchSavingMelodyProjectIdsFlowUseCase
import com.kintmin.domain.melody_studio.usecase.OpenMelodySoundUseCase
import com.kintmin.domain.melody_studio.usecase.ReserveMelodySaveUseCase
import com.kintmin.domain.melody_studio.usecase.UpdateMelodyScoreUseCase
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.port.background_work.StartMelodySave
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.ui.melody_edit.material.MelodyAudioProblem
import com.kintmin.presentation.ui.melody_edit.material.MelodyMaterialLoader
import com.kintmin.presentation.ui.melody_edit.navigation.MelodyEditScreenRoute
import io.mockk.Runs
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MelodyEditViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    /** 저장된 악보와 곡으로 저장을 시작한 때를 일어난 순서대로 담는다. */
    private val writes = mutableListOf<Any>()
    private var updateResult = Result.success(Unit)
    private val melodyPlayer = mockk<MelodyPlayer>(relaxed = true)

    private var storedScore = MelodyScore()
    private var subscribersAtCleanup: Int? = null
    private val source = MutableStateFlow<MelodyMaterialSource?>(MelodyMaterialSource("녹음", "/a.m4a"))
    private var sourceDurationMs = 10_000L
    private val pickedFile = CompletableDeferred<MelodyAudioLayer>()
    private val waveform = AudioWaveform(peaks = listOf(1), loadedBucketCount = 1)
    private val playable = MelodySound.Playable(mockk<MelodyPcm>(), isComplete = true)
    private val sounds = mutableMapOf<MelodyMaterial, Flow<MelodySound>>()

    private fun viewModel() = MelodyEditViewModel(
        savedStateHandle = SavedStateHandle(),
        fetchMelodyProjectFlowUseCase = mockk<FetchMelodyProjectFlowUseCase> {
            every { this@mockk.invoke(any()) } returns flowOf(
                MelodyProject(
                    id = 3,
                    name = "새 멜로디 1",
                    score = storedScore,
                    createdTime = LocalDateTime(2026, 12, 22, 0, 0),
                    changedTime = LocalDateTime(2026, 12, 22, 0, 0),
                    audioMediaId = null,
                    isUnfinished = true,
                ),
            )
        },
        fetchSavingMelodyProjectIdsFlowUseCase = mockk<FetchSavingMelodyProjectIdsFlowUseCase> {
            every { this@mockk.invoke() } returns flowOf(emptySet())
        },
        fetchAudioMediaDetailFlowUseCase = mockk(relaxed = true),
        materialLoader = MelodyMaterialLoader(
            openMelodySoundUseCase = mockk<OpenMelodySoundUseCase> {
                every { this@mockk.invoke(any()) } answers { sounds.getOrPut(firstArg()) { MutableStateFlow(MelodySound.Preparing) } }
            },
            fetchMelodyMaterialSourceFlowUseCase = mockk<FetchMelodyMaterialSourceFlowUseCase> { every { this@mockk.invoke(any()) } returns source },
            measureAudioDurationUseCase = mockk<MeasureAudioDurationUseCase> { coEvery { this@mockk.invoke(any()) } answers { Result.success(sourceDurationMs) } },
            extractAudioWaveformUseCase = mockk<ExtractAudioWaveformUseCase> { every { this@mockk.invoke(any(), any()) } returns flowOf(waveform) },
        ),
        createMelodyAudioLayerUseCase = mockk<CreateMelodyAudioLayerUseCase> {
            coEvery { fromSong(any()) } answers {
                Result.success(MelodyAudioLayer.initial(MelodyMaterial.AppAudio(firstArg()), sourceDurationMs))
            }
            coEvery { fromFile(any()) } coAnswers { Result.success(pickedFile.await()) }
        },
        deleteUnusedMelodyMaterialsUseCase = mockk { coEvery { this@mockk.invoke() } answers { subscribersAtCleanup = sounds.values.sumOf { (it as MutableStateFlow).subscriptionCount.value }; Result.success(0) } },
        updateMelodyScoreUseCase = mockk<UpdateMelodyScoreUseCase> {
            coEvery { this@mockk.invoke(3, any()) } answers {
                writes += secondArg<MelodyScore>()
                updateResult
            }
        },
        reserveMelodySaveUseCase = mockk<ReserveMelodySaveUseCase> {
            every { this@mockk.invoke(any()) } returns Result.success(Unit)
        },
        releaseMelodySaveUseCase = mockk(relaxed = true),
        startMelodySave = mockk<StartMelodySave> {
            every { start(any(), any()) } answers {
                writes += "start"
                Result.success(Unit)
            }
        },
        melodyPlayer = melodyPlayer,
        playbackController = mockk(relaxed = true),
        notificationNotice = mockk(relaxed = true),
        autoSaveScope = CoroutineScope(dispatcher),
    )

    private val MelodyEditViewModel.notes: List<MelodyNote> get() = (uiState.value.score.layers.single() as MelodyNoteLayer).notes

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        // 라우트 역직렬화가 android.os.Bundle 을 거쳐 호스트 테스트의 스텁에서 터진다.
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every { any<SavedStateHandle>().toRoute(MelodyEditScreenRoute::class, any()) } returns MelodyEditScreenRoute(projectId = 3)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    @Test
    fun `화면이 바로 사라져도 마지막 음표까지 저장한다`() {
        val viewModel = viewModel()
        val store = ViewModelStore().apply { put("melody", viewModel) }
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))

        store.clear()

        assertEquals(viewModel.uiState.value.score, writes.last())
    }

    @Test
    fun `고치지 않았으면 나갈 때 저장하지 않는다`() {
        val store = ViewModelStore().apply { put("melody", viewModel()) }

        store.clear()

        assertEquals(emptyList<Any>(), writes)
    }

    @Test
    fun `자동 저장에 실패한 악보는 다음에 다시 저장한다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        updateResult = Result.failure(IllegalStateException())
        viewModel.sendIntent(MelodyEditIntent.OnStop)
        writes.clear()

        viewModel.sendIntent(MelodyEditIntent.OnStop)

        assertEquals(listOf(viewModel.uiState.value.score), writes)
    }

    @Test
    fun `곡으로 저장하기 전에 지금 악보를 먼저 저장한다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))

        viewModel.sendIntent(MelodyEditIntent.OnConfirmSave("내 곡"))

        assertEquals(listOf(viewModel.uiState.value.score, "start"), writes)
    }

    @Test
    fun `악보를 저장하지 못하면 옛 악보로 곡을 만들지 않는다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))
        updateResult = Result.failure(IllegalStateException())

        viewModel.sendIntent(MelodyEditIntent.OnConfirmSave("내 곡"))

        assertEquals(false, "start" in writes)
    }

    @Test
    fun `음표는 누르거나 끈 자리에서 격자에 붙는다`() {
        val viewModel = viewModel()
        val grid = viewModel.uiState.value.grid.tick
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))

        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = grid + grid - 1, midi = 60))
        assertEquals(MelodyNote(startTick = grid, lengthTick = grid, midi = 60), viewModel.notes.single())

        viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 0, deltaTick = grid * 2 - 1, deltaRow = -2))
        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)
        viewModel.sendIntent(MelodyEditIntent.OnDragNoteEnd(index = 0, deltaTick = -grid * 4))
        assertEquals(MelodyNote(startTick = grid * 3, lengthTick = grid, midi = 62), viewModel.notes.single())
    }

    @Test
    fun `일곱으로 세는 곡에서는 음표가 마디마다 처음부터 센 격자에 붙고, 끝을 늘이면 마디 선에도 붙는다`() {
        storedScore = MelodyScore(beatsPerBar = 7, layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD)))
        val (bar, quarter) = storedScore.ticksPerBar to MelodyGrid.Quarter.tick
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnOpenLayer(0))
        viewModel.sendIntent(MelodyEditIntent.OnSelectGrid(MelodyGrid.Quarter))

        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = bar + 1, midi = 60))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 2 * bar - 1, midi = 62))
        assertEquals(listOf(MelodyNote(bar, quarter, 60), MelodyNote(bar + 3 * quarter, quarter / 2, 62)), viewModel.notes)

        viewModel.resizeNote(index = 0, deltaTick = 5 * quarter / 2)
        assertEquals(MelodyNote(bar, bar, 60), viewModel.notes.first())
    }

    @Test
    fun `같은 높이의 음표와 겹치게 찍지 않는다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.DRUMS))
        viewModel.sendIntent(MelodyEditIntent.OnSelectGrid(MelodyGrid.Eighth))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 36))
        viewModel.sendIntent(MelodyEditIntent.OnSelectGrid(MelodyGrid.Quarter))

        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = MelodyGrid.Eighth.tick + 1, midi = 36))

        val (first, second) = viewModel.notes
        assertEquals(first.endTick, second.startTick)
        assertEquals(MelodyGrid.Quarter.tick, second.endTick)
    }

    private fun MelodyEditViewModel.resizeNote(index: Int, deltaTick: Int) {
        sendIntent(MelodyEditIntent.OnDragNoteEnd(index, deltaTick))
        sendIntent(MelodyEditIntent.OnGrabEnded)
    }

    @Test
    fun `새 음표는 마지막으로 만진 음표의 길이를 따르고 간격을 고르면 그 길이로 돌아간다`() {
        val viewModel = viewModel()
        val eighth = MelodyGrid.Eighth.tick
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnSelectGrid(MelodyGrid.Eighth))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))

        viewModel.resizeNote(index = 0, deltaTick = eighth * 2)
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = eighth * 3, midi = 62))
        assertEquals(MelodyNote(startTick = eighth * 3, lengthTick = eighth * 3, midi = 62), viewModel.notes.last())

        viewModel.sendIntent(MelodyEditIntent.OnSelectGrid(MelodyGrid.Sixteenth))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = eighth * 6, midi = 64))
        assertEquals(MelodyGrid.Sixteenth.tick, viewModel.notes.last().lengthTick)

        viewModel.sendIntent(MelodyEditIntent.OnTapNote(0))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = eighth * 8, midi = 65))
        assertEquals(eighth * 3, viewModel.notes.last().lengthTick)

        viewModel.sendIntent(MelodyEditIntent.OnSelectGrid(MelodyGrid.Eighth))
        viewModel.sendIntent(MelodyEditIntent.OnDragNote(viewModel.notes.lastIndex, deltaTick = eighth, deltaRow = 0))
        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = eighth * 12, midi = 65))
        assertEquals(eighth * 3, viewModel.notes.last().lengthTick)
    }

    @Test
    fun `간격보다 잘게 찍은 음표는 음높이만 바꾸거나 끝을 건드려도 박자가 그대로다`() {
        val viewModel = viewModel()
        val sixteenth = MelodyGrid.Sixteenth.tick
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnSelectGrid(MelodyGrid.Sixteenth))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = sixteenth, midi = 60))
        viewModel.sendIntent(MelodyEditIntent.OnSelectGrid(MelodyGrid.Quarter))

        viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 0, deltaTick = 5, deltaRow = -4))
        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)
        viewModel.resizeNote(index = 0, deltaTick = 5)

        assertEquals(MelodyNote(startTick = sixteenth, lengthTick = sixteenth, midi = 64), viewModel.notes.single())
    }

    @Test
    fun `간격보다 짧은 음표를 이어 찍어도 길이가 없는 음표가 생기지 않는다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnSelectGrid(MelodyGrid.Sixteenth))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))
        viewModel.sendIntent(MelodyEditIntent.OnSelectGrid(MelodyGrid.Quarter))
        viewModel.sendIntent(MelodyEditIntent.OnTapNote(0))

        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = MelodyGrid.Quarter.tick - 1, midi = 60))

        val (first, second) = viewModel.notes
        assertEquals(first.copy(startTick = first.endTick), second)
    }

    @Test
    fun `끄는 도중에 지우거나 되돌리면 손을 뗄 때까지 다른 음표가 바뀌지 않는다`() {
        val viewModel = viewModel()
        val grid = viewModel.uiState.value.grid.tick
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = grid * 4, midi = 67))
        val neighbor = viewModel.notes.last()

        viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 0, deltaTick = grid, deltaRow = 0))
        viewModel.sendIntent(MelodyEditIntent.OnClickDeleteNotes)
        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)
        viewModel.sendIntent(MelodyEditIntent.OnClickRedo)
        viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 0, deltaTick = grid * 2, deltaRow = 0))
        assertEquals(listOf(neighbor), viewModel.notes)

        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)
        viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 0, deltaTick = grid, deltaRow = 0))
        assertEquals(neighbor.startTick + grid, viewModel.notes.single().startTick)
    }

    @Test
    fun `끌어 놓은 음표에 가려진 음표는 남지 않고 한 번에 되돌린다`() {
        val viewModel = viewModel()
        val grid = viewModel.uiState.value.grid.tick
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.DRUMS))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 36))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = grid, midi = 36))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 38))
        val before = viewModel.notes

        viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 1, deltaTick = -grid, deltaRow = 0))
        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)
        assertEquals(listOf(before[0], before[2]), viewModel.notes)

        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)
        assertEquals(before, viewModel.notes)
    }

    @Test
    fun `음표를 누르면 뗄 때까지 소리가 나고 끌면 옮긴 음으로 이어진다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))
        clearMocks(melodyPlayer)

        viewModel.sendIntent(MelodyEditIntent.OnPressNote(0))
        viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 0, deltaTick = 0, deltaRow = -1))
        verify { melodyPlayer.holdNote(MelodyInstrument.LEAD, 60.0) }
        verify { melodyPlayer.moveHeldNote(viewModel.notes.single().pitch) }
        verify(exactly = 0) { melodyPlayer.releaseNote() }

        viewModel.sendIntent(MelodyEditIntent.OnReleaseNote)
        verify { melodyPlayer.releaseNote() }
    }

    @Test
    fun `건반과 음표를 함께 누르다 한쪽을 떼어도 나중에 누른 소리는 이어진다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))
        clearMocks(melodyPlayer)

        viewModel.sendIntent(MelodyEditIntent.OnPressKey(64))
        viewModel.sendIntent(MelodyEditIntent.OnPressNote(0))
        viewModel.sendIntent(MelodyEditIntent.OnReleaseKey)

        verify(exactly = 0) { melodyPlayer.releaseNote() }
    }

    @Test
    fun `재생 중에 잡은 음표도 재생이 멈춘 뒤에는 끌면 소리가 난다`() {
        every { melodyPlayer.isPlaying } returns true
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))
        viewModel.sendIntent(MelodyEditIntent.OnClickPlayPause)
        viewModel.sendIntent(MelodyEditIntent.OnPressNote(0))
        viewModel.sendIntent(MelodyEditIntent.OnClickPlayPause)

        viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 0, deltaTick = 0, deltaRow = -1))

        verify { melodyPlayer.holdNote(MelodyInstrument.LEAD, viewModel.notes.single().pitch) }
    }

    @Test
    fun `건반 사이의 음은 누르면 그 높이로 들리고, 끌어 옮겨도 벗어난 만큼을 지킨다`() {
        val note = MelodyNote(0, beat, 60, cents = 50)
        storedScore = MelodyScore(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, listOf(note))))
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnOpenLayer(0))

        viewModel.sendIntent(MelodyEditIntent.OnPressNote(0))
        viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 0, deltaTick = 0, deltaRow = -1))

        verify { melodyPlayer.holdNote(MelodyInstrument.LEAD, 60.5) }
        verify { melodyPlayer.moveHeldNote(61.5) }
        assertEquals(listOf(note.copy(midi = 61)), viewModel.notes)
    }

    @Test
    fun `누른 채 화면이 가려지면 소리를 놓는다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnPressKey(60))

        viewModel.sendIntent(MelodyEditIntent.OnStop)

        verify { melodyPlayer.releaseNote() }
    }

    @Test
    fun `재생 중에 음표를 눌러도 재생을 끊지 않는다`() {
        every { melodyPlayer.isPlaying } returns true
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))
        viewModel.sendIntent(MelodyEditIntent.OnClickPlayPause)
        clearMocks(melodyPlayer, answers = false)

        viewModel.sendIntent(MelodyEditIntent.OnPressNote(0))
        viewModel.sendIntent(MelodyEditIntent.OnPressKey(60))

        verify(exactly = 0) { melodyPlayer.holdNote(any(), any()) }
    }

    /** 킥은 맨 아랫줄, 스네어는 그 윗줄이다. */
    private fun drumViewModel(vararg notes: Pair<Int, Int>) = viewModel().apply {
        sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.DRUMS))
        notes.forEach { (tick, midi) -> sendIntent(MelodyEditIntent.OnTapEmpty(tick, midi)) }
    }

    private fun MelodyEditViewModel.selectBox(ticks: IntRange, rows: IntRange) {
        sendIntent(MelodyEditIntent.OnDragSelectionBox(MelodySelectionBox(ticks.last, ticks.first, rows.last, rows.first)))
        sendIntent(MelodyEditIntent.OnSelectionBoxEnded)
    }

    private val beat = MelodyNote.TICKS_PER_BEAT
    private val bar = MelodyScore().ticksPerBar

    @Test
    fun `복제하면 다음 마디의 같은 박에 놓이고 이어 누르면 반복되고 하나씩 되돌린다`() {
        val viewModel = drumViewModel(0 to 36, beat * 2 to 36, beat to 38)
        viewModel.selectBox(ticks = 0..bar, rows = 5..5)

        viewModel.sendIntent(MelodyEditIntent.OnClickDuplicateNotes)
        val once = viewModel.notes
        viewModel.sendIntent(MelodyEditIntent.OnClickDuplicateNotes)

        assertEquals(
            listOf(0, 2, 4, 6, 8, 10).map { it * beat },
            viewModel.notes.filter { it.midi == 36 }.map { it.startTick },
        )
        assertEquals(listOf(beat), viewModel.notes.filter { it.midi == 38 }.map { it.startTick })
        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)
        assertEquals(once, viewModel.notes)
    }

    @Test
    fun `3박에서는 두 박에 걸친 리듬도 마디를 넘나들지 않고 다음 마디의 같은 박에 복제한다`() {
        storedScore = MelodyScore(beatsPerBar = 3)
        val viewModel = drumViewModel(0 to 36, beat to 36)
        viewModel.selectBox(ticks = 0..beat, rows = 5..5)

        viewModel.sendIntent(MelodyEditIntent.OnClickDuplicateNotes)

        assertEquals(listOf(0, 1, 3, 4).map { it * beat }, viewModel.notes.map { it.startTick })
    }

    @Test
    fun `일곱으로 세는 곡에서는 8분음표 하나를 복제하면 바로 다음 8분음표 자리에 놓인다`() {
        storedScore = MelodyScore(beatsPerBar = 7)
        val viewModel = drumViewModel(0 to 36)
        viewModel.selectBox(ticks = 0..1, rows = 5..5)

        viewModel.sendIntent(MelodyEditIntent.OnClickDuplicateNotes)

        assertEquals(listOf(0, beat / 2), viewModel.notes.map { it.startTick })
    }

    @Test
    fun `복제할 자리에 같은 음표가 이미 있으면 겹쳐 쌓지 않고 거기서 이어 반복한다`() {
        val viewModel = drumViewModel(0 to 36, beat to 36)
        viewModel.selectBox(ticks = 0..1, rows = 5..5)

        viewModel.sendIntent(MelodyEditIntent.OnClickDuplicateNotes)
        assertEquals(listOf(0, beat), viewModel.notes.map { it.startTick })

        viewModel.sendIntent(MelodyEditIntent.OnClickDuplicateNotes)
        assertEquals(listOf(0, beat, beat * 2), viewModel.notes.map { it.startTick })
    }

    @Test
    fun `끌던 손을 떼기 전에 복제해도 덮인 음표가 남지 않는다`() {
        val viewModel = drumViewModel(0 to 36, beat to 36)
        viewModel.selectBox(ticks = 0..1, rows = 5..5)

        viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 0, deltaTick = beat, deltaRow = 0))
        viewModel.sendIntent(MelodyEditIntent.OnClickDuplicateNotes)
        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)

        assertEquals(listOf(beat, beat * 2), viewModel.notes.map { it.startTick })
    }

    @Test
    fun `고른 음표를 끌면 함께 옮기고 하나가 끝에 닿으면 모양을 지킨 채 멈춘다`() {
        val viewModel = drumViewModel(beat to 38, beat * 3 to 36, beat * 8 to 36)
        val other = viewModel.notes.last()
        viewModel.selectBox(ticks = 0..bar, rows = 0..5)

        viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 1, deltaTick = -bar, deltaRow = 3))
        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)

        assertEquals(listOf(0 to 38, beat * 2 to 36), viewModel.notes.minus(other).map { it.startTick to it.midi })
        assertEquals(other, viewModel.notes.last())
    }

    @Test
    fun `여러 개를 고른 채 빈칸이나 드럼을 누르면 악보는 그대로 두고 선택만 푼다`() {
        val viewModel = drumViewModel(0 to 36, beat to 36)
        val before = viewModel.notes

        listOf(MelodyEditIntent.OnTapEmpty(bar, 38), MelodyEditIntent.OnTapNote(0)).forEach { tap ->
            viewModel.selectBox(ticks = 0..bar, rows = 0..5)
            assertEquals(setOf(0, 1), viewModel.uiState.value.selectedNoteIndices)
            viewModel.sendIntent(tap)
            assertEquals(emptySet<Int>(), viewModel.uiState.value.selectedNoteIndices)
        }

        assertEquals(before, viewModel.notes)
    }

    @Test
    fun `재생하다가 자리를 끌면 손을 뗀 자리부터 이어 튼다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))
        viewModel.sendIntent(MelodyEditIntent.OnClickPlayPause)

        viewModel.sendIntent(MelodyEditIntent.OnSeek(100))
        viewModel.sendIntent(MelodyEditIntent.OnSeek(200))
        verify(exactly = 0) { melodyPlayer.play(any(), 100, any()) }
        viewModel.sendIntent(MelodyEditIntent.OnSeekEnded)

        verify { melodyPlayer.play(any(), 200, any()) }
        assertEquals(true, viewModel.uiState.value.isPlaying)
    }

    @Test
    fun `끌기 하나는 한 번에 되돌린다`() {
        val viewModel = viewModel()
        val grid = viewModel.uiState.value.grid.tick
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        viewModel.sendIntent(MelodyEditIntent.OnTapEmpty(tick = 0, midi = 60))
        (1..5).forEach { viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 0, deltaTick = grid * it, deltaRow = -it)) }
        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)

        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)

        assertEquals(MelodyNote(startTick = 0, lengthTick = grid, midi = 60), viewModel.notes.single())
    }

    @Test
    fun `음원이 재생하는 도중에 열리고 닫혀도 재생기가 바로 알고 화면을 나가면 놓는다`() {
        val material = MelodyMaterial.AppAudio(1)
        val sound = MutableStateFlow<MelodySound>(MelodySound.Preparing)
        sounds[material] = sound
        storedScore = MelodyScore(layers = listOf(MelodyAudioLayer(material, AudioEditTimeline.initial(1_000))))
        val pcmOf = slot<(MelodyMaterial) -> MelodyPcm?>()
        every { melodyPlayer.play(any(), any(), capture(pcmOf)) } just Runs
        val store = ViewModelStore().apply { put("melody", viewModel().apply { sendIntent(MelodyEditIntent.OnClickPlayPause) }) }
        assertEquals(null, pcmOf.captured(material))

        val pcm = mockk<MelodyPcm>()
        sound.value = MelodySound.Playable(pcm, isComplete = false)
        assertEquals(pcm, pcmOf.captured(material))
        sound.value = MelodySound.Disconnected
        assertEquals(null, pcmOf.captured(material))

        store.clear()
        // 쓰는 중인 복사본은 치우지 않으므로 놓은 뒤에 치워야 한다.
        assertEquals(0, subscribersAtCleanup)
    }

    private fun audioViewModel(material: MelodyMaterial, sound: MelodySound = playable, durationMs: Long = 10_000): MelodyEditViewModel {
        sounds[material] = MutableStateFlow(sound)
        storedScore = MelodyScore(layers = listOf(MelodyAudioLayer.initial(material, durationMs)))
        return viewModel().apply { sendIntent(MelodyEditIntent.OnOpenLayer(0)) }
    }

    private val MelodyEditViewModel.audioLayer get() = uiState.value.score.layers[0] as MelodyAudioLayer

    @Test
    fun `레이어에 얹은 곡이 비밀 곡이 되면 제목과 파형이 남지 않는다`() {
        val material = MelodyMaterial.AppAudio(1)
        val viewModel = audioViewModel(material)
        assertEquals("녹음", viewModel.uiState.value.materials.getValue(material).title)

        source.value = null

        val state = viewModel.uiState.value.materials.getValue(material)
        assertEquals(null, state.title)
        assertEquals(AudioWaveform.EMPTY, state.waveform)
    }

    @Test
    fun `끊긴 음원이 있으면 곡으로 저장하지 않는다`() {
        val viewModel = audioViewModel(MelodyMaterial.AppAudio(1), sound = MelodySound.Disconnected)

        viewModel.sendIntent(MelodyEditIntent.OnConfirmSave("내 곡"))

        assertEquals(false, "start" in writes)
    }

    @Test
    fun `원본이 짧아지면 길이에 맞출 때까지 곡으로 저장하지 않는다`() {
        sourceDurationMs = 4_000
        val viewModel = audioViewModel(MelodyMaterial.AppAudio(1), durationMs = 10_000)
        assertEquals(MelodyAudioProblem.Shortened, viewModel.uiState.value.saveBlocker)

        viewModel.sendIntent(MelodyEditIntent.OnClickFitToSource)
        viewModel.sendIntent(MelodyEditIntent.OnConfirmSave("내 곡"))

        assertEquals(true, "start" in writes)
    }

    @Test
    fun `끊긴 음원을 다시 고르면 배치와 소리 크기를 남기고 음원만 바꾼다`() {
        val viewModel = audioViewModel(MelodyMaterial.AppAudio(1), sound = MelodySound.Disconnected)
        viewModel.sendIntent(MelodyEditIntent.OnChangeVolume(0, 0.4f))
        viewModel.sendIntent(MelodyEditIntent.OnDragClip(layerIndex = 0, index = 0, positionMs = 3_000))
        val before = viewModel.audioLayer

        viewModel.sendIntent(MelodyEditIntent.OnClickAppSong(replacedLayerIndex = 0))
        viewModel.sendIntent(MelodyEditIntent.OnSelectSong(9))

        assertEquals(before.copy(material = MelodyMaterial.AppAudio(9)), viewModel.audioLayer)
        assertEquals(1, viewModel.uiState.value.score.layers.size)
    }

    @Test
    fun `조각을 끈 것은 한 번에 되돌리고 되돌린 배치가 저장된다`() {
        val viewModel = audioViewModel(MelodyMaterial.AppAudio(1))
        val before = viewModel.audioLayer
        (1..5L).forEach { viewModel.sendIntent(MelodyEditIntent.OnDragClip(layerIndex = 0, index = 0, positionMs = it * 100)) }
        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)
        viewModel.sendIntent(MelodyEditIntent.OnStop)

        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)
        viewModel.sendIntent(MelodyEditIntent.OnStop)

        assertEquals(before, viewModel.audioLayer)
        assertEquals(viewModel.uiState.value.score, writes.last())
    }

    @Test
    fun `조각을 줄이면 곡 끝에 무음이 남지 않는다`() {
        val viewModel = audioViewModel(MelodyMaterial.AppAudio(1), durationMs = 10_000)

        viewModel.sendIntent(MelodyEditIntent.OnDragClipEdge(layerIndex = 0, index = 0, AudioEditTimeline.Edge.End, ms = 4_000))

        assertEquals(4_000, viewModel.uiState.value.score.endMs)
    }

    private fun twoAudioLayersViewModel(): MelodyEditViewModel {
        val materials = listOf(MelodyMaterial.AppAudio(1), MelodyMaterial.AppAudio(2))
        materials.forEach { sounds[it] = MutableStateFlow(playable) }
        storedScore = MelodyScore(layers = materials.map { MelodyAudioLayer.initial(it, 10_000) })
        return viewModel()
    }

    @Test
    fun `자르고 지우는 것은 고른 레이어에만 한다`() {
        val viewModel = twoAudioLayersViewModel()
        val (first, second) = viewModel.uiState.value.score.layers

        viewModel.sendIntent(MelodyEditIntent.OnSelectClip(layerIndex = 1, index = 0))
        viewModel.sendIntent(MelodyEditIntent.OnSeek(4_000))
        viewModel.sendIntent(MelodyEditIntent.OnClickSplitOrMerge)
        viewModel.sendIntent(MelodyEditIntent.OnSelectClip(layerIndex = 1, index = 1))
        viewModel.sendIntent(MelodyEditIntent.OnClickDeleteClip)

        val expected = (second as MelodyAudioLayer).let { it.arranged(it.timeline.split(4_000).delete(1)) }
        assertEquals(listOf(first, expected), viewModel.uiState.value.score.layers)
    }

    @Test
    fun `조각을 잡은 사이 레이어가 지워지면 그 자리로 밀려 온 레이어는 건드리지 않는다`() {
        val viewModel = twoAudioLayersViewModel()
        val second = viewModel.uiState.value.score.layers[1]
        viewModel.sendIntent(MelodyEditIntent.OnGrabClip(layerIndex = 0, index = 0))

        viewModel.sendIntent(MelodyEditIntent.OnDeleteLayer(0))
        viewModel.sendIntent(MelodyEditIntent.OnDragClip(layerIndex = 0, index = 0, positionMs = 2_000))
        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)

        assertEquals(listOf(second), viewModel.uiState.value.score.layers)
        assertEquals(null, viewModel.uiState.value.selectedAudioLayer)
    }

    @Test
    fun `끌던 조각을 놓아 버리면 잡기 전의 배치로 돌아간다`() {
        val viewModel = audioViewModel(MelodyMaterial.AppAudio(1))
        val before = viewModel.audioLayer
        viewModel.sendIntent(MelodyEditIntent.OnGrabClip(layerIndex = 0, index = 0))
        viewModel.sendIntent(MelodyEditIntent.OnDragClipEdge(layerIndex = 0, index = 0, AudioEditTimeline.Edge.End, ms = 4_000))

        viewModel.sendIntent(MelodyEditIntent.OnCancelClipGrab)
        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)

        assertEquals(before, viewModel.audioLayer)
    }

    @Test
    fun `되돌려서 레이어가 되살아나면 보던 것과 다른 레이어를 열어 두지 않는다`() {
        storedScore = MelodyScore(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD), MelodyNoteLayer(MelodyInstrument.BASS)))
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnDeleteLayer(0))
        viewModel.sendIntent(MelodyEditIntent.OnOpenLayer(0))

        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)

        assertEquals(null, viewModel.uiState.value.openedLayer)
    }

    @Test
    fun `뒤에 더한 레이어를 되돌려도 보던 레이어는 닫지 않는다`() {
        storedScore = MelodyScore(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD)))
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.BASS))
        viewModel.sendIntent(MelodyEditIntent.OnOpenLayer(0))

        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)

        assertEquals(MelodyInstrument.LEAD, viewModel.uiState.value.openedLayer?.instrument)
    }

    @Test
    fun `되돌려서 레이어가 되살아나면 고르지 않은 레이어를 자르지 않는다`() {
        val material = MelodyMaterial.AppAudio(1)
        sounds[material] = MutableStateFlow(playable)
        storedScore = MelodyScore(layers = List(2) { MelodyAudioLayer.initial(material, 10_000) })
        val viewModel = viewModel()
        val before = viewModel.uiState.value.score
        viewModel.sendIntent(MelodyEditIntent.OnDeleteLayer(0))
        viewModel.sendIntent(MelodyEditIntent.OnSelectClip(layerIndex = 0, index = 0))
        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)

        viewModel.sendIntent(MelodyEditIntent.OnSeek(4_000))
        viewModel.sendIntent(MelodyEditIntent.OnClickSplitOrMerge)

        assertEquals(before, viewModel.uiState.value.score)
    }

    @Test
    fun `짧아진 원본에 남는 소리가 없으면 비우지 않고 음원 전체를 놓는다`() {
        sourceDurationMs = 3_000
        val material = MelodyMaterial.AppAudio(1)
        sounds[material] = MutableStateFlow(playable)
        val tail = AudioEditTimeline.initial(10_000, MelodyAudioLayer.GUARANTEED_END_MS).split(6_000).delete(0)
        storedScore = MelodyScore(layers = listOf(MelodyAudioLayer(material, tail)))
        val viewModel = viewModel().apply { sendIntent(MelodyEditIntent.OnOpenLayer(0)) }

        viewModel.sendIntent(MelodyEditIntent.OnClickFitToSource)

        assertEquals(MelodyAudioLayer.initial(material, 3_000), viewModel.audioLayer)
    }

    @Test
    fun `끊긴 음원에 같은 파일을 다시 고르면 다시 연다`() {
        val material = MelodyMaterial.DeviceAudio("content://media/1", "녹음")
        val viewModel = audioViewModel(material, sound = MelodySound.Disconnected)
        // 권한을 되돌려 주어 새로 열면 읽힌다
        sounds[material] = MutableStateFlow(playable)

        viewModel.sendIntent(MelodyEditIntent.OnClickAudioFile(replacedLayerIndex = 0))
        viewModel.sendIntent(MelodyEditIntent.OnPickAudioFiles(listOf("content://picked")))
        pickedFile.complete(MelodyAudioLayer.initial(material, 10_000))

        assertEquals(null, viewModel.uiState.value.saveBlocker)
    }

    @Test
    fun `음원을 가져오는 사이 레이어가 밀려도 고르던 레이어에 잇는다`() {
        val broken = MelodyMaterial.AppAudio(1)
        sounds[broken] = MutableStateFlow(MelodySound.Disconnected)
        storedScore = MelodyScore(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD), MelodyAudioLayer.initial(broken, 10_000)))
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnClickAudioFile(replacedLayerIndex = 1))
        viewModel.sendIntent(MelodyEditIntent.OnPickAudioFiles(listOf("content://picked")))

        viewModel.sendIntent(MelodyEditIntent.OnDeleteLayer(0))
        val picked = MelodyAudioLayer.initial(MelodyMaterial.CopiedAudio("a.mp3", "녹음"), 10_000)
        pickedFile.complete(picked)

        assertEquals(listOf(picked), viewModel.uiState.value.score.layers)
    }

    @Test
    fun `음원을 가져오는 중에는 곡으로 저장하지 않는다`() {
        val viewModel = audioViewModel(MelodyMaterial.AppAudio(1))
        viewModel.sendIntent(MelodyEditIntent.OnPickAudioFiles(listOf("content://picked")))

        viewModel.sendIntent(MelodyEditIntent.OnConfirmSave("내 곡"))

        assertEquals(false, "start" in writes)
    }

    @Test
    fun `음원을 가져오는 사이 레이어가 다 차면 더 넣지 않는다`() {
        storedScore = MelodyScore(layers = List(MelodyScore.MAX_LAYER_COUNT - 1) { MelodyNoteLayer(MelodyInstrument.LEAD) })
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnPickAudioFiles(listOf("content://picked")))

        viewModel.sendIntent(MelodyEditIntent.OnAddLayer(MelodyInstrument.LEAD))
        pickedFile.complete(MelodyAudioLayer.initial(MelodyMaterial.AppAudio(1), 10_000))

        assertEquals(MelodyScore.MAX_LAYER_COUNT, viewModel.uiState.value.score.layers.size)
    }

    /** 한 마디 울리는 화음. */
    private val chords = performChords(
        sample = ChordSample.Linked(ChordProgression(ChordKind.MAJOR)),
        pattern = ChordPattern.BLOCK,
        instrument = MelodyInstrument.SOFT_LEAD,
        placement = ChordPlacement(MelodyScore(), layerIndex = null, startTick = 0),
    )
    private val melody = MelodyNoteLayer(MelodyInstrument.LEAD, List(4) { MelodyNote(it * bar, bar, midi = 72) })

    @Test
    fun `박자를 바꿔도 음표는 그대로고, 빠르기와 함께 한 번에 되돌아간다`() {
        storedScore = MelodyScore(layers = listOf(melody))
        val viewModel = viewModel()

        viewModel.sendIntent(MelodyEditIntent.OnChangeTempo(bpm = 90, beatsPerBar = 3))
        assertEquals(storedScore.copy(bpm = 90, beatsPerBar = 3), viewModel.uiState.value.score)

        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)
        assertEquals(storedScore, viewModel.uiState.value.score)
    }

    @Test
    fun `화음은 재생선이 있는 마디에 베이스와 나눠 붙고, 이어 붙이면 같은 레이어의 다음 마디에 들어간다`() {
        storedScore = MelodyScore(layers = listOf(melody))
        val viewModel = viewModel().apply { sendIntent(MelodyEditIntent.OnOpenLayer(0)) }
        viewModel.sendIntent(MelodyEditIntent.OnSeek(storedScore.msOf(bar) + 100))

        repeat(2) {
            viewModel.sendIntent(MelodyEditIntent.OnClickAddChords)
            viewModel.sendIntent(MelodyEditIntent.OnPasteChords(chords))
        }

        val state = viewModel.uiState.value
        val upper = checkNotNull(state.openedLayer)
        val bass = state.score.layers.last() as MelodyNoteLayer
        assertEquals(listOf(melody, upper, bass), state.score.layers)
        listOf(upper, bass).forEach { layer -> assertEquals(listOf(1, 2), layer.notes.map { it.startTick / bar }.distinct()) }
        assertEquals(upper.notes.filter { it.startTick >= 2 * bar }, upper.notes.slice(state.selectedNoteIndices))
        assertEquals(null, state.chordPlacement)
    }

    @Test
    fun `붙인 화음은 한 번에 되돌아간다`() {
        storedScore = MelodyScore(layers = listOf(melody))
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnClickAddChords)
        viewModel.sendIntent(MelodyEditIntent.OnPasteChords(chords))

        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)

        assertEquals(storedScore, viewModel.uiState.value.score)
    }

    @Test
    fun `붙인 화음의 흐름은 끌면 따라가고 레이어를 지우면 나머지를 가리키며, 음표가 모두 사라지면 없어졌다가 되돌리면 돌아온다`() {
        storedScore = MelodyScore(layers = listOf(melody, melody))
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnClickAddChords)
        viewModel.sendIntent(MelodyEditIntent.OnPasteChords(chords))
        fun parts() = viewModel.uiState.value.score.chordSections.flatMap { it.parts }.map { it.layerIndex to it.startTick }
        assertEquals(listOf(2 to 0, 3 to 0), parts())

        listOf(beat, 2 * beat).forEach { viewModel.sendIntent(MelodyEditIntent.OnDragNote(index = 0, deltaTick = it, deltaRow = 0)) }
        viewModel.sendIntent(MelodyEditIntent.OnGrabEnded)
        assertEquals(listOf(2 to 2 * beat, 3 to 0), parts())

        listOf(3, 0).forEach { viewModel.sendIntent(MelodyEditIntent.OnDeleteLayer(it)) }
        assertEquals(listOf(1 to 2 * beat, null to 0), parts())

        viewModel.sendIntent(MelodyEditIntent.OnDeleteLayer(1))
        assertEquals(emptyList<Pair<Int?, Int>>(), parts())

        repeat(4) { viewModel.sendIntent(MelodyEditIntent.OnClickUndo) }
        assertEquals(listOf(2 to 0, 3 to 0), parts())
    }

    @Test
    fun `음표를 끌어 다른 화음 위를 지나가도 흐름은 음표를 따라가고, 제자리로 돌아오면 그대로다`() {
        storedScore = MelodyScore(layers = listOf(melody))
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnSeek(storedScore.msOf(bar) + 100))
        repeat(2) {
            viewModel.sendIntent(MelodyEditIntent.OnClickAddChords)
            viewModel.sendIntent(MelodyEditIntent.OnPasteChords(chords))
        }
        val pasted = viewModel.uiState.value

        // 붙인 채로 골라져 있는 뒤 화음을 앞 화음 너머로 끈다.
        fun drag(beats: Int) = viewModel.sendIntent(
            MelodyEditIntent.OnDragNote(pasted.selectedNoteIndices.first(), deltaTick = beats * beat, deltaRow = 0),
        )
        (-1 downTo -8).forEach(::drag)
        assertEquals(listOf(bar, 0), viewModel.uiState.value.score.chordSections.map { it.startTick })

        (-7..0).forEach(::drag)
        assertEquals(pasted.score, viewModel.uiState.value.score)
    }

    @Test
    fun `붙인 화음을 눌러 바꾸면 보던 자리에서 그 화음만 바뀌고, 한 번에 되돌아간다`() {
        storedScore = MelodyScore(layers = listOf(melody))
        val viewModel = viewModel()
        repeat(2) {
            viewModel.sendIntent(MelodyEditIntent.OnClickAddChords)
            viewModel.sendIntent(MelodyEditIntent.OnPasteChords(chords))
        }
        val before = viewModel.uiState.value

        viewModel.sendIntent(MelodyEditIntent.OnClickChord(sectionIndex = 0, link = 0))
        assertEquals(0, viewModel.uiState.value.clickedLink)
        val opened = checkNotNull(viewModel.uiState.value.chordPlacement)
        val song = checkNotNull(opened.section).song
        val changed = song.copy(progression = song.progression.replacing(0, Chord(PitchName(PitchLetter.A), ChordKind.MINOR)))
        val performance = performChords(changed, ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD, placement = opened)
        viewModel.sendIntent(MelodyEditIntent.OnPasteChords(performance))

        val after = viewModel.uiState.value
        assertEquals(setOf(changed, before.score.chordSections.last().song), after.score.chordSections.map { it.song }.toSet())
        assertEquals(before.run { positionMs to openedLayerIndex }, after.run { positionMs to openedLayerIndex })
        assertEquals(emptySet<Int>(), after.selectedNoteIndices)
        assertEquals(null, after.chordPlacement)

        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)
        assertEquals(before.score, viewModel.uiState.value.score)
    }

    @Test
    fun `듣다가 화음을 고르러 가면 재생을 멈추고 멈춘 자리의 마디에 붙인다`() {
        storedScore = MelodyScore(layers = listOf(melody))
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnClickPlayPause)
        every { melodyPlayer.currentPositionMs } returns storedScore.msOf(2 * bar)

        viewModel.sendIntent(MelodyEditIntent.OnClickAddChords)

        assertEquals(false, viewModel.uiState.value.isPlaying)
        assertEquals(2 * bar, viewModel.uiState.value.chordPlacement?.startTick)
    }

    @Test
    fun `화음을 고르는 사이 가져온 음원은 화음을 붙여도 남는다`() {
        val audio = MelodyAudioLayer.initial(MelodyMaterial.AppAudio(1), 10_000)
        storedScore = MelodyScore(layers = listOf(melody))
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnPickAudioFiles(listOf("content://picked")))
        viewModel.sendIntent(MelodyEditIntent.OnClickAddChords)
        pickedFile.complete(audio)

        viewModel.sendIntent(MelodyEditIntent.OnPasteChords(chords))

        assertEquals(listOf(melody, audio), viewModel.uiState.value.score.layers.take(2))
    }

    @Test
    fun `붙인 화음을 고치는 사이 가져온 음원은 반영해도 남는다`() {
        val audio = MelodyAudioLayer.initial(MelodyMaterial.AppAudio(1), 10_000)
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnClickAddChords)
        viewModel.sendIntent(MelodyEditIntent.OnPasteChords(chords))
        val pasted = viewModel.uiState.value.score.layers
        viewModel.sendIntent(MelodyEditIntent.OnPickAudioFiles(listOf("content://picked")))
        viewModel.sendIntent(MelodyEditIntent.OnClickChord(sectionIndex = 0, link = 0))
        pickedFile.complete(audio)

        viewModel.sendIntent(MelodyEditIntent.OnPasteChords(chords))

        assertEquals(pasted + audio, viewModel.uiState.value.score.layers)
    }

    /** 마디마다 네 박씩 올라가는 멜로디. */
    private val rising = MelodyNoteLayer(
        MelodyInstrument.LEAD,
        List(12) { MelodyNote(it * beat, beat, listOf(60, 62, 64, 65)[it % 4] + it / 4 * 2) },
    )
    private var playedScore: MelodyScore? = null
    private var playedFromMs = 0L

    /** 튼 것을 적어 두고, 멈출 때까지 울린다. */
    private fun recordPlaying() {
        every { melodyPlayer.play(any(), any(), any()) } answers {
            playedScore = firstArg()
            playedFromMs = secondArg()
            every { melodyPlayer.isPlaying } returns true
            every { melodyPlayer.currentPositionMs } returns playedFromMs
        }
        every { melodyPlayer.pause() } answers { every { melodyPlayer.isPlaying } returns false }
    }

    private fun MelodyScore.notesIn(range: IntRange): List<MelodyNote> =
        (layers.first() as MelodyNoteLayer).notes.filter { it.startTick in range }.sortedBy { it.startTick }

    /** 둘째 마디의 음표를 골라 바꿔 들어 보러 간다. */
    private fun varyingSecondBar() = viewModel().apply {
        sendIntent(MelodyEditIntent.OnOpenLayer(0))
        selectBox(ticks = bar + 1 until 2 * bar, rows = 0..200)
        sendIntent(MelodyEditIntent.OnClickVaryNotes)
    }

    @Test
    fun `고른 음표를 바꿔 들어 보면 그 마디만 들려주고, 고르기 전에는 악보를 고치지 않는다`() {
        storedScore = MelodyScore(layers = listOf(rising))
        recordPlaying()
        val viewModel = varyingSecondBar()
        fun sounding() = viewModel.uiState.value.varying?.sounding

        viewModel.sendIntent(MelodyEditIntent.OnClickVariation(NoteVariation.RETROGRADE))
        val heard = checkNotNull(playedScore)
        assertEquals(storedScore.msOf(bar), playedFromMs)
        assertEquals(listOf(67, 66, 64, 62), heard.notesIn(bar until 2 * bar).map { it.midi })
        assertEquals(emptyList<MelodyNote>(), heard.notesIn(2 * bar until 3 * bar))
        assertEquals(NoteVariation.RETROGRADE, sounding())

        viewModel.sendIntent(MelodyEditIntent.OnClickVariation(NoteVariation.OCTAVE_UP))
        assertEquals(NoteVariation.OCTAVE_UP, sounding())
        assertEquals(listOf(74, 76, 78, 79), playedScore?.notesIn(bar until 2 * bar)?.map { it.midi })

        viewModel.sendIntent(MelodyEditIntent.OnClickVariation(NoteVariation.OCTAVE_UP))
        assertEquals(null, sounding())
        assertEquals(false, melodyPlayer.isPlaying)
        assertEquals(storedScore, viewModel.uiState.value.score)
    }

    @Test
    fun `바꿔 듣던 것은 고른 마디가 끝나거나, 닫거나, 화면이 가려지면 멈춘다`() {
        storedScore = MelodyScore(layers = listOf(rising))
        recordPlaying()
        listOf<(MelodyEditViewModel) -> Unit>(
            {
                every { melodyPlayer.currentPositionMs } returns storedScore.msOf(2 * bar)
                dispatcher.scheduler.advanceTimeBy(1_000)
            },
            { it.sendIntent(MelodyEditIntent.OnDismissVariations) },
            { it.sendIntent(MelodyEditIntent.OnStop) },
        ).forEach { leave ->
            val viewModel = varyingSecondBar()
            viewModel.sendIntent(MelodyEditIntent.OnClickVariation(NoteVariation.RETROGRADE))
            dispatcher.scheduler.advanceTimeBy(1_000)
            assertEquals(true, melodyPlayer.isPlaying)

            leave(viewModel)

            assertEquals(false, melodyPlayer.isPlaying)
            assertEquals(null, viewModel.uiState.value.varying?.sounding)
        }
    }

    @Test
    fun `고르면 들은 그대로 그 음표만 바뀐 채 골라져 있고, 한 번에 되돌아간다`() {
        storedScore = MelodyScore(layers = listOf(rising))
        recordPlaying()
        val viewModel = varyingSecondBar()
        viewModel.sendIntent(MelodyEditIntent.OnClickVariation(NoteVariation.DIMINUTION))
        val heard = playedScore?.notesIn(0 until 2 * bar)

        viewModel.sendIntent(MelodyEditIntent.OnChooseVariation(NoteVariation.DIMINUTION))

        val state = viewModel.uiState.value
        val changed = state.selectedNoteIndices.map(viewModel.notes::get)
        assertEquals(null, state.varying)
        assertEquals(false, melodyPlayer.isPlaying)
        assertEquals(heard, state.score.notesIn(0 until 2 * bar))
        assertEquals(state.score.notesIn(bar until 2 * bar), changed.sortedBy { it.startTick })
        assertEquals(rising.notes.filter { it.startTick >= 2 * bar }, state.score.notesIn(2 * bar until 3 * bar))

        viewModel.sendIntent(MelodyEditIntent.OnClickUndo)
        assertEquals(storedScore, viewModel.uiState.value.score)
    }

    @Test
    fun `레이어를 통째로 바꿀 때는 재생선이 있는 마디부터 들려주고, 고른 뒤에도 목록에 머문다`() {
        storedScore = MelodyScore(layers = listOf(rising))
        recordPlaying()
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnSeek(storedScore.msOf(bar) + 100))

        viewModel.sendIntent(MelodyEditIntent.OnClickVaryLayer(0))
        viewModel.sendIntent(MelodyEditIntent.OnClickVariation(NoteVariation.OCTAVE_UP))
        assertEquals(storedScore.msOf(bar), playedFromMs)

        viewModel.sendIntent(MelodyEditIntent.OnChooseVariation(NoteVariation.OCTAVE_UP))
        assertEquals(rising.notes.map { it.midi + 12 }, viewModel.uiState.value.score.notesIn(0 until 3 * bar).map { it.midi })
        assertEquals(null, viewModel.uiState.value.openedLayerIndex)
        assertEquals(emptySet<Int>(), viewModel.uiState.value.selectedNoteIndices)
    }

    @Test
    fun `바꿔 듣는 사이 가져온 음원과 붙인 화음의 흐름은 고른 뒤에도 남는다`() {
        val audio = MelodyAudioLayer.initial(MelodyMaterial.AppAudio(1), 10_000)
        val viewModel = viewModel()
        viewModel.sendIntent(MelodyEditIntent.OnClickAddChords)
        viewModel.sendIntent(MelodyEditIntent.OnPasteChords(chords))
        val pasted = viewModel.uiState.value.score
        viewModel.sendIntent(MelodyEditIntent.OnPickAudioFiles(listOf("content://picked")))
        viewModel.sendIntent(MelodyEditIntent.OnClickVaryLayer(0))
        pickedFile.complete(audio)

        viewModel.sendIntent(MelodyEditIntent.OnChooseVariation(NoteVariation.TOP_ONLY))

        val score = viewModel.uiState.value.score
        assertEquals(1, score.notesIn(0 until bar).size)
        assertEquals(pasted.layers.drop(1) + audio, score.layers.drop(1))
        assertEquals(pasted.chordSections, score.chordSections)
    }

    @Test
    fun `화음과 베이스를 넣을 레이어를 다 만들 수 없으면 고르기 전에 알린다`() {
        storedScore = MelodyScore(layers = List(MelodyScore.MAX_LAYER_COUNT - 1) { melody })
        val viewModel = viewModel()
        val events = mutableListOf<MelodyEditEvent>()
        val collecting = CoroutineScope(dispatcher).launch { viewModel.eventFlow.collect { events += it } }

        viewModel.sendIntent(MelodyEditIntent.OnClickAddChords)

        collecting.cancel()
        assertEquals(null, viewModel.uiState.value.chordPlacement)
        assertEquals(true, events.single() is MelodyEditEvent.ShowToast)
    }
}
