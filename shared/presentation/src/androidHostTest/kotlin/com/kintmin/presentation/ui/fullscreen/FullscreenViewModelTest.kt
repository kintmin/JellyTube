package com.kintmin.presentation.ui.fullscreen

import com.kintmin.domain.app_setting.model.FullscreenLayout
import com.kintmin.domain.app_setting.usecase.FetchFullscreenLayoutFlowUseCase
import com.kintmin.domain.app_setting.usecase.UpdateFullscreenLayoutUseCase
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FullscreenViewModelTest {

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
        every { this@mockk(any()) } returns flowOf(listOf(mockk<PlaylistTrackAggregate> { every { audioMedia } returns this@FullscreenViewModelTest.audioMedia }))
    }
    private var lyrics = listOf(LyricsLine(0L, "첫 줄"), LyricsLine(10_000L, "둘째 줄"))
    private val getLyrics = mockk<GetPlaybackLyricsUseCase> { coEvery { this@mockk(any()) } answers { lyrics } }
    private val getVariant = mockk<GetLyricsVariantUseCase> { coEvery { this@mockk(any(), any()) } returns Result.failure(IllegalStateException()) }
    private val layoutFlow = MutableStateFlow(FullscreenLayout.DEFAULT)
    private val updateLayout = mockk<UpdateFullscreenLayoutUseCase> { coEvery { this@mockk(any()) } returns Result.success(Unit) }

    private fun viewModel() = FullscreenViewModel(
        playbackController = playback,
        getPlaylistUseCase = getPlaylist,
        fetchAudioMediaDetailFlowUseCase = fetchDetail,
        getPlaybackLyricsUseCase = getLyrics,
        getLyricsVariantUseCase = getVariant,
        fetchFullscreenLayoutFlowUseCase = mockk { every { this@mockk() } returns layoutFlow },
        updateFullscreenLayoutUseCase = updateLayout,
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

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
        vm.sendIntent(FullscreenIntent.OnInteract)
        advanceTimeBy(CHROME_HIDE_DELAY.inWholeMilliseconds - 100)
        assertTrue(vm.uiState.value.isChromeVisible)
    }

    @Test
    fun `빈 곳을 누르면 조작부를 걷고 다시 누르면 띄운다`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.sendIntent(FullscreenIntent.OnTapEmptyArea)
        runCurrent()
        assertFalse(vm.uiState.value.isChromeVisible)
        vm.sendIntent(FullscreenIntent.OnTapEmptyArea)
        runCurrent()
        assertTrue(vm.uiState.value.isChromeVisible)
    }

    @Test
    fun `편집 중에는 조작부가 사라지지 않는다`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.sendIntent(FullscreenIntent.OnClickEdit)
        advanceTimeBy(CHROME_HIDE_DELAY.inWholeMilliseconds * 3)
        assertTrue(vm.uiState.value.isChromeVisible)
        assertTrue(vm.uiState.value.showsLyrics)
    }

    @Test
    fun `항상 보이기를 켠 것은 조작부가 사라져도 남는다`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.sendIntent(FullscreenIntent.OnTogglePin(FullscreenPin.DISC))
        advanceTimeBy(CHROME_HIDE_DELAY.inWholeMilliseconds + 1)

        assertFalse(vm.uiState.value.isChromeVisible)
        assertTrue(vm.uiState.value.showsDisc)
        assertFalse(vm.uiState.value.showsLyrics)
        coVerify { updateLayout(FullscreenLayout.DEFAULT.copy(pinsDisc = true)) }
    }

    @Test
    fun `배치는 손을 뗄 때 저장한다`() = runTest(dispatcher) {
        val vm = viewModel()
        val moved = FullscreenLayout.DEFAULT.copy(lyricsLineCount = 5)
        vm.sendIntent(FullscreenIntent.OnChangeLayout(moved))
        runCurrent()
        assertEquals(moved, vm.uiState.value.layout)
        coVerify(exactly = 0) { updateLayout(any()) }

        vm.sendIntent(FullscreenIntent.OnFinishLayoutChange)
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
    fun `다른 곡을 고르면 그 곡으로 건너뛰고 지금 곡이면 건너뛰지 않는다`() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.sendIntent(FullscreenIntent.OnSelectTrack(3))
        runCurrent()
        verify(exactly = 0) { playback.skipTo(any()) }

        vm.sendIntent(FullscreenIntent.OnSelectTrack(2))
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
}
