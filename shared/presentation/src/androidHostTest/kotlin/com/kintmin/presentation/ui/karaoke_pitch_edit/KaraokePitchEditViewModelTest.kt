package com.kintmin.presentation.ui.karaoke_pitch_edit

import com.kintmin.domain.audio_media.model.AudioFile
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchStatus
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.usecase.GetKaraokePitchStatusUseCase
import com.kintmin.presentation.port.playback.KaraokePlayer
import com.kintmin.presentation.ui.karaoke_pitch_edit.navigation.KaraokePitchEditScreenRoute
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class KaraokePitchEditViewModelTest {

    private val aggregate = mockk<PlaylistTrackAggregate>(relaxed = true) {
        every { audioMedia.name } returns "제목"
        every { audioMedia.audioFile } returns AudioFile.App("song.m4a")
        every { audioMedia.audioDuration } returns 240.seconds
    }

    private val details = MutableStateFlow(listOf(aggregate))
    private val karaokePlayer = mockk<KaraokePlayer>(relaxed = true)

    private fun viewModel() = KaraokePitchEditViewModel(
        savedStateHandle = SavedStateHandle(),
        fetchAudioMediaDetailFlowUseCase = mockk<FetchAudioMediaDetailFlowUseCase> {
            every { this@mockk.invoke(any()) } returns details
        },
        getKaraokePitchStatusUseCase = mockk<GetKaraokePitchStatusUseCase> {
            coEvery { this@mockk.invoke(any()) } returns KaraokePitchStatus.Analyzed(listOf(PitchNote(1_000, 1_600, 64)))
        },
        saveKaraokePitchNotesUseCase = mockk(relaxed = true),
        karaokePlayer = karaokePlayer,
        playbackController = mockk(relaxed = true),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // 라우트 역직렬화가 android.os.Bundle 을 거쳐 호스트 테스트의 스텁에서 터진다.
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            any<SavedStateHandle>().toRoute(KaraokePitchEditScreenRoute::class, any())
        } returns KaraokePitchEditScreenRoute(audioMediaId = 3, positionMs = 83_000, guideVolume = 0.2f, originalVolume = 0.7f)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    @Test
    fun `보기 화면에서 듣던 자리와 소리 크기로 시작한다`() {
        val state = viewModel().uiState.value

        assertEquals(83_000L, state.positionMs)
        assertEquals(0.2f, state.guideVolume)
        assertEquals(0.7f, state.originalVolume)
        verify { karaokePlayer.setGuideVolume(0.2f) }
        verify { karaokePlayer.setOriginalVolume(0.7f) }
    }

    @Test
    fun `재생하면 이어받은 자리부터 튼다`() {
        val viewModel = viewModel()

        viewModel.sendIntent(KaraokePitchEditIntent.OnClickPlayPause)

        verify { karaokePlayer.play("song.m4a", any(), 83_000) }
    }

    @Test
    fun `멈추면 폴링을 기다리지 않고 재생기가 멈춘 자리를 쓴다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(KaraokePitchEditIntent.OnClickPlayPause)
        every { karaokePlayer.isPlaying } returns true
        every { karaokePlayer.currentPositionMs } returns 91_234

        viewModel.sendIntent(KaraokePitchEditIntent.OnClickPlayPause)

        assertEquals(91_234L, viewModel.uiState.value.positionMs)
        assertEquals(false, viewModel.uiState.value.isPlaying)
    }

    @Test
    fun `고치는 사이 곡의 소리가 바뀌면 닫는다`() = runBlocking {
        val viewModel = viewModel()

        details.value = listOf(mockk(relaxed = true) { every { audioMedia.audioFile } returns AudioFile.App("new.m4a") })

        assertEquals(
            KaraokePitchEditEvent.NavigateToBack,
            viewModel.eventFlow.first { it is KaraokePitchEditEvent.NavigateToBack },
        )
    }

    @Test
    fun `곡 길이를 모르면 마지막 음표의 끝을 길이로 본다`() {
        every { aggregate.audioMedia.audioDuration } returns null

        assertEquals(1_600L, viewModel().uiState.value.durationMs)
    }
}
