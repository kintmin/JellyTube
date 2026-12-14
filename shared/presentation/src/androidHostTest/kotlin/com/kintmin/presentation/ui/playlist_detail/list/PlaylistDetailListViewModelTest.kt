package com.kintmin.presentation.ui.playlist_detail.list

import com.kintmin.domain.audio_media.model.AudioFile
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_track.model.AudioTrack
import com.kintmin.domain.audio_track.model.AudioTrackAggregate
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaListFlowUseCase
import com.kintmin.presentation.ui.playlist_detail.navigation.PlaylistDetailScreenRoute
import com.kintmin.domain.audio_media.usecase.CheckAudioPlayableUseCase
import com.kintmin.presentation.port.PlaybackController
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistDetailListViewModelTest {

    private val audioListFlow = MutableSharedFlow<List<AudioTrackAggregate>>()
    private val playbackController = mockk<PlaybackController>(relaxed = true)
    private val checkAudioPlayable = mockk<CheckAudioPlayableUseCase>()

    // 검색어 debounce 를 가상 시간으로 넘기려면 ViewModel 과 테스트가 같은 스케줄러여야 한다.
    private lateinit var mainDispatcher: TestDispatcher

    @Before
    fun setUp() {
        mainDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(mainDispatcher)
        // 호스트 JVM 에는 Bundle 구현이 없어 실제 toRoute 는 터진다.
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            any<SavedStateHandle>().toRoute(PlaylistDetailScreenRoute::class, any())
        } returns PlaylistDetailScreenRoute(playlistId = 7)
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
        Dispatchers.resetMain()
    }

    private fun createViewModel() = PlaylistDetailListViewModel(
        savedStateHandle = SavedStateHandle(),
        fetchAudioMediaListFlowUseCase = mockk<FetchAudioMediaListFlowUseCase> {
            every { this@mockk(any()) } returns audioListFlow
        },
        deleteAudioTrackListUseCase = mockk(relaxed = true),
        deleteAudioMediaListUseCase = mockk(relaxed = true),
        updateTrackSequenceUseCase = mockk(relaxed = true),
        mediaControllerManager = playbackController,
        checkAudioPlayableUseCase = checkAudioPlayable,
        appLog = mockk(relaxed = true),
    )

    @Test
    fun `DB 가 답하기 전에는 빈 플레이리스트로 보이지 않는다`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }

        assertFalse(viewModel.uiState.value.isLoaded)
    }

    @Test
    fun `DB 가 빈 목록을 주면 빈 플레이리스트로 보인다`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }

        audioListFlow.emit(emptyList())

        assertTrue(viewModel.uiState.value.isLoaded)
        assertEquals(emptyList<PlaylistDetailListItemUiState>(), viewModel.uiState.value.audioList)
    }

    @Test
    fun `검색어는 곡 제목을 초성으로도 걸러낸다`() = runTest(mainDispatcher) {
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }

        audioListFlow.emit(listOf(aggregate(1, "밤양갱"), aggregate(2, "Love wins all")))
        viewModel.sendIntent(PlaylistDetailListIntent.OnChangeSearchText("ㅂㅇㄱ"))
        advanceTimeBy(SEARCH_DEBOUNCE_PASSED_MILLIS)

        assertEquals(listOf(1), viewModel.uiState.value.audioList.map { it.id })
    }

    @Test
    fun `검색어를 지우면 목록이 모두 돌아온다`() = runTest(mainDispatcher) {
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }

        audioListFlow.emit(listOf(aggregate(1, "밤양갱"), aggregate(2, "Love wins all")))
        viewModel.sendIntent(PlaylistDetailListIntent.OnChangeSearchText("ㅂㅇㄱ"))
        advanceTimeBy(SEARCH_DEBOUNCE_PASSED_MILLIS)
        viewModel.sendIntent(PlaylistDetailListIntent.OnChangeSearchText(""))

        assertEquals(listOf(1, 2), viewModel.uiState.value.audioList.map { it.id })
    }

    @Test
    fun `원본을 열 수 없는 곡을 누르면 재생하지 않고 알린다`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { checkAudioPlayable(1, DEVICE_URI) } returns false
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        val events = mutableListOf<PlaylistDetailListEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }

        audioListFlow.emit(listOf(aggregate(1, "밤양갱", AudioFile.Device(DEVICE_URI))))
        viewModel.sendIntent(PlaylistDetailListIntent.OnClickAudioItem(viewModel.uiState.value.audioList.single()))

        assertEquals(listOf(PlaylistDetailListEvent.ShowAudioUnavailable(1, "밤양갱")), events)
        coVerify(exactly = 0) { playbackController.playFromPlaylist(any(), any(), any()) }
    }

    @Test
    fun `원본을 열 수 있는 곡은 재생한다`() = runTest(UnconfinedTestDispatcher()) {
        coEvery { checkAudioPlayable(1, DEVICE_URI) } returns true
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }

        audioListFlow.emit(listOf(aggregate(1, "밤양갱", AudioFile.Device(DEVICE_URI))))
        viewModel.sendIntent(PlaylistDetailListIntent.OnClickAudioItem(viewModel.uiState.value.audioList.single()))

        coVerify { playbackController.playFromPlaylist(7, 1, any()) }
    }

    private fun aggregate(id: Int, name: String, audioFile: AudioFile = AudioFile.App("$id.m4a")) = AudioTrackAggregate(
        audioMedia = AudioMedia(
            id = id,
            source = "",
            name = name,
            artist = "",
            description = "",
            audioDuration = null,
            audioFile = audioFile,
            imageFileFullPath = null,
            createdTime = ADDED_TIME,
        ),
        audioTrack = AudioTrack(id, 7, trackSequence = id, trackAddedTime = ADDED_TIME),
    )

    private companion object {
        const val SEARCH_DEBOUNCE_PASSED_MILLIS = 300L
        const val DEVICE_URI = "content://media/external/audio/media/1"
        val ADDED_TIME = LocalDateTime(2026, 1, 1, 0, 0)
    }
}
