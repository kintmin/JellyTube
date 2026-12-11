package com.kintmin.presentation.ui.listening_mode

import com.kintmin.domain.app_setting.ListeningModeTexts
import com.kintmin.domain.app_setting.model.ListeningModeCamera
import com.kintmin.domain.app_setting.model.ListeningModeEffects
import com.kintmin.domain.app_setting.model.ListeningModeLayout
import com.kintmin.domain.app_setting.model.ListeningModePin
import com.kintmin.domain.app_setting.model.ListeningModePlaybackBarStyle
import com.kintmin.domain.app_setting.model.ListeningModeScreenEffect
import com.kintmin.domain.app_setting.model.ListeningModeWeather
import com.kintmin.domain.app_setting.usecase.FetchListeningModeLayoutFlowUseCase
import com.kintmin.domain.app_setting.usecase.UpdateListeningModeLayoutUseCase
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.listening_mode.usecase.EndListeningModeSessionUseCase
import com.kintmin.domain.listening_mode.usecase.StartListeningModeSessionUseCase
import com.kintmin.domain.lyrics.model.LyricsLine
import com.kintmin.domain.lyrics.usecase.GetLyricsVariantUseCase
import com.kintmin.domain.lyrics.usecase.GetPlaybackLyricsUseCase
import com.kintmin.domain.playlist.model.Playlist
import com.kintmin.domain.playlist.usecase.GetPlaylistUseCase
import com.kintmin.presentation.port.PlaybackController
import com.kintmin.presentation.port.model.MediaControlData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ListeningModeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private fun item(id: Int) = MediaControlData("$id", "/$id.m4a", "곡 $id", "", "아티스트 $id", 200_000L, null)

    private val playback = mockk<PlaybackController>(relaxed = true) {
        every { playingMediaItem } returns item(3)
        every { playOrder } returns listOf(item(1), item(3), item(2))
        every { currentPlaylistId } returns 7
        every { currentPosition } returns 0L
        every { playbackDuration } returns 200_000L
        every { isPlaying } returns true
    }
    private val getPlaylist = mockk<GetPlaylistUseCase> {
        coEvery { this@mockk(7) } returns Result.success(mockk<Playlist> { every { imageFileFullPath } returns "/cover.jpg" })
    }
    private val audioMedia = mockk<AudioMedia> {
        every { lyricFileFullPath } returns "/3.lrc"
        every { editedAudioFileFullPath } returns null
    }
    private val fetchDetail = mockk<FetchAudioMediaDetailFlowUseCase> {
        every { this@mockk(any()) } returns flowOf(listOf(mockk<PlaylistTrackAggregate> { every { audioMedia } returns this@ListeningModeViewModelTest.audioMedia }))
    }
    private var lyrics = listOf(LyricsLine(0L, "첫 줄"), LyricsLine(10_000L, "둘째 줄"))
    private val getLyrics = mockk<GetPlaybackLyricsUseCase> { coEvery { this@mockk(any()) } answers { lyrics } }
    private val getVariant = mockk<GetLyricsVariantUseCase> { coEvery { this@mockk(any(), any()) } returns Result.failure(IllegalStateException()) }
    private val unpinned = ListeningModeLayout.DEFAULT.copy(shown = emptySet())
    private val layoutFlow = MutableStateFlow(unpinned)
    private val updateLayout = mockk<UpdateListeningModeLayoutUseCase> { coEvery { this@mockk(any()) } returns Result.success(Unit) }
    private val startSession = mockk<StartListeningModeSessionUseCase>(relaxed = true)
    private val endSession = mockk<EndListeningModeSessionUseCase>(relaxed = true)

    private fun viewModel() = ListeningModeViewModel(
        playbackController = playback,
        getPlaylistUseCase = getPlaylist,
        fetchAudioMediaDetailFlowUseCase = fetchDetail,
        getPlaybackLyricsUseCase = getLyrics,
        getLyricsVariantUseCase = getVariant,
        fetchListeningModeLayoutFlowUseCase = mockk { every { this@mockk() } returns layoutFlow },
        updateListeningModeLayoutUseCase = updateLayout,
        startListeningModeSessionUseCase = startSession,
        endListeningModeSessionUseCase = endSession,
        appLog = mockk(relaxed = true),
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `보이면 감상모드 표식을 남기고 가려지면 지운다`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.sendIntent(ListeningModeIntent.OnShown)
        runCurrent()
        coVerify(exactly = 1) { startSession(any()) }

        vm.sendIntent(ListeningModeIntent.OnHidden)
        runCurrent()
        coVerify(exactly = 1) { endSession() }
    }

    @Test
    fun `남기는 중에 가려지면 남기기가 끝난 뒤에 지운다`() = runTest(dispatcher) {
        val steps = mutableListOf<String>()
        coEvery { startSession(any()) } coAnswers {
            steps += "남기기 시작"
            delay(100)
            steps += "남기기 끝"
        }
        coEvery { endSession() } coAnswers { steps += "지우기" }
        val vm = viewModel()
        vm.sendIntent(ListeningModeIntent.OnShown)
        vm.sendIntent(ListeningModeIntent.OnHidden)
        advanceUntilIdle()

        assertEquals(listOf("남기기 시작", "남기기 끝", "지우기"), steps)
    }

    @Test
    fun `손대지 않으면 3초 뒤 조작부가 사라진다`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceTimeBy(CHROME_HIDE_DELAY.inWholeMilliseconds - 1)
        assertTrue(vm.uiState.value.isChromeVisible)
        advanceTimeBy(2)
        assertFalse(vm.uiState.value.isChromeVisible)
    }

    @Test
    fun `조작부를 만지면 사라지기까지 다시 센다`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceTimeBy(CHROME_HIDE_DELAY.inWholeMilliseconds - 100)
        vm.sendIntent(ListeningModeIntent.OnInteract)
        advanceTimeBy(CHROME_HIDE_DELAY.inWholeMilliseconds - 100)
        assertTrue(vm.uiState.value.isChromeVisible)
    }

    @Test
    fun `빈 곳을 누르면 조작부를 걷고 다시 누르면 띄운다`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.sendIntent(ListeningModeIntent.OnTapEmptyArea)
        runCurrent()
        assertFalse(vm.uiState.value.isChromeVisible)
        vm.sendIntent(ListeningModeIntent.OnTapEmptyArea)
        runCurrent()
        assertTrue(vm.uiState.value.isChromeVisible)
    }

    @Test
    fun `편집 중에는 조작부가 사라지지 않는다`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.sendIntent(ListeningModeIntent.OnClickEdit)
        advanceTimeBy(CHROME_HIDE_DELAY.inWholeMilliseconds * 3)
        assertTrue(vm.uiState.value.isChromeVisible)
    }

    @Test
    fun `표시를 켠 것은 조작부가 사라져도 남는다`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.sendIntent(ListeningModeIntent.OnTogglePin(ListeningModePin.DISC))
        advanceTimeBy(CHROME_HIDE_DELAY.inWholeMilliseconds + 1)

        assertFalse(vm.uiState.value.isChromeVisible)
        assertTrue(vm.uiState.value.showsDisc)
        assertFalse(vm.uiState.value.showsLyrics)
        coVerify { updateLayout(unpinned.copy(shown = setOf(ListeningModePin.DISC))) }
    }

    @Test
    fun `표시를 끈 것은 화면을 눌러도 편집 중에도 보이지 않는다`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        assertTrue(vm.uiState.value.isChromeVisible)
        assertFalse(vm.uiState.value.showsLyrics)
        assertFalse(vm.uiState.value.showsPlaybackBar)
        assertFalse(vm.uiState.value.showsDisc)

        vm.sendIntent(ListeningModeIntent.OnClickEdit)
        runCurrent()
        assertFalse(vm.uiState.value.showsLyrics || vm.uiState.value.showsPlaybackBar || vm.uiState.value.showsDisc)
    }

    @Test
    fun `재생바 모양과 이펙트는 고르는 즉시 저장한다`() = runTest(dispatcher) {
        val vm = viewModel()
        val effects = ListeningModeEffects(ListeningModeWeather.NONE, ListeningModeScreenEffect.FILM, ListeningModeCamera.SWAY)
        vm.sendIntent(ListeningModeIntent.OnSelectPlaybackBarStyle(ListeningModePlaybackBarStyle.TEXT))
        vm.sendIntent(ListeningModeIntent.OnSelectEffects(effects))
        runCurrent()

        coVerify { updateLayout(unpinned.copy(playbackBarStyle = ListeningModePlaybackBarStyle.TEXT, effects = effects)) }
    }

    @Test
    fun `글씨를 넣고 고치고 지운다`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.sendIntent(ListeningModeIntent.OnAddText("비 오는 밤"))
        runCurrent()
        val id = vm.uiState.value.layout.texts.single().id

        vm.sendIntent(ListeningModeIntent.OnEditText(id, "눈 오는 밤"))
        runCurrent()
        assertEquals("눈 오는 밤", vm.uiState.value.layout.texts.single().content)

        vm.sendIntent(ListeningModeIntent.OnRemoveText(id))
        runCurrent()
        assertTrue(vm.uiState.value.layout.texts.isEmpty())
        coVerify(exactly = 3) { updateLayout(any()) }
    }

    @Test
    fun `글씨가 다섯 개면 더 넣지 않고 저장도 하지 않는다`() = runTest(dispatcher) {
        val vm = viewModel()
        repeat(ListeningModeTexts.MAX_COUNT) { vm.sendIntent(ListeningModeIntent.OnAddText("글씨 $it")) }
        runCurrent()

        vm.sendIntent(ListeningModeIntent.OnAddText("여섯 번째"))
        runCurrent()

        assertEquals(ListeningModeTexts.MAX_COUNT, vm.uiState.value.layout.texts.size)
        coVerify(exactly = ListeningModeTexts.MAX_COUNT) { updateLayout(any()) }
    }

    @Test
    fun `배치는 손을 뗄 때 저장한다`() = runTest(dispatcher) {
        val vm = viewModel()
        val moved = unpinned.copy(lyricsLineCount = 5)
        vm.sendIntent(ListeningModeIntent.OnChangeLayout(moved))
        runCurrent()
        assertEquals(moved, vm.uiState.value.layout)
        coVerify(exactly = 0) { updateLayout(any()) }

        vm.sendIntent(ListeningModeIntent.OnFinishLayoutChange)
        runCurrent()
        coVerify { updateLayout(moved) }
    }

    @Test
    fun `표지는 듣고 있는 플레이리스트의 것이고 곡은 재생 순서대로 담는다`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        val state = vm.uiState.value
        assertEquals("/cover.jpg", state.coverImagePath)
        assertEquals(listOf(1, 3, 2), state.tracks.map { it.mediaId })
        assertEquals(1, state.currentTrackIndex)
    }

    @Test
    fun `재생 위치만 바뀌면 화면 상태는 그대로 두고 위치만 내보낸다`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        val before = vm.uiState.value
        every { playback.currentPosition } returns 5_000L

        vm.sendIntent(ListeningModeIntent.OnRefresh)
        runCurrent()

        assertSame(before, vm.uiState.value)
        assertEquals(5.seconds, vm.position.value)
    }

    @Test
    fun `끄는 동안에는 폴링이 위치를 되돌리지 않고 손을 떼면 그 자리로 옮긴다`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.sendIntent(ListeningModeIntent.OnChangeSeek(42f))
        vm.sendIntent(ListeningModeIntent.OnRefresh)
        runCurrent()
        assertEquals(42.seconds, vm.position.value)

        vm.sendIntent(ListeningModeIntent.OnFinishSeek)
        runCurrent()
        verify { playback.seek(42.seconds) }
    }

    @Test
    fun `다른 곡을 고르면 그 곡으로 건너뛰고 지금 곡이면 건너뛰지 않는다`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.sendIntent(ListeningModeIntent.OnSelectTrack(3))
        runCurrent()
        verify(exactly = 0) { playback.skipTo(any()) }

        vm.sendIntent(ListeningModeIntent.OnSelectTrack(2))
        runCurrent()
        verify { playback.skipTo(2) }
    }

    @Test
    fun `싱크 있는 가사를 담는다`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        assertEquals(listOf("첫 줄", "둘째 줄"), vm.uiState.value.lyricLines.map { it.text })
        assertEquals(0, vm.uiState.value.activeLyricIndex)
    }

    @Test
    fun `싱크 없는 가사는 비운다`() = runTest(dispatcher) {
        lyrics = listOf(LyricsLine(null, "첫 줄"), LyricsLine(null, "둘째 줄"))
        val vm = viewModel()
        runCurrent()
        assertTrue(vm.uiState.value.lyricLines.isEmpty())
    }

    @Test
    fun `편집 중에는 늦게 돌아온 저장값이 화면의 배치를 되돌리지 않는다`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.sendIntent(ListeningModeIntent.OnClickEdit)
        val dragging = unpinned.copy(lyricsLineCount = 5)
        vm.sendIntent(ListeningModeIntent.OnChangeLayout(dragging))
        runCurrent()

        layoutFlow.value = unpinned.copy(lyricsLineCount = 1)
        runCurrent()
        assertEquals(dragging, vm.uiState.value.layout)
    }

    @Test
    fun `같은 곡을 듣는 중에 재생 순서가 바뀌면 음반의 곡 목록도 바뀐다`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        every { playback.playOrder } returns listOf(item(2), item(3), item(1))
        vm.sendIntent(ListeningModeIntent.OnRefresh)
        runCurrent()

        assertEquals(listOf(2, 3, 1), vm.uiState.value.tracks.map { it.mediaId })
    }

    @Test
    fun `표지 경로를 읽기 전에는 표지가 준비되지 않은 상태다`() = runTest(dispatcher) {
        val vm = viewModel()
        assertFalse(vm.uiState.value.isCoverLoaded)
        runCurrent()
        assertTrue(vm.uiState.value.isCoverLoaded)
    }
}
