package com.kintmin.presentation.ui.karaoke_pitch

import com.kintmin.domain.audio_media.model.AudioFile
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchStatus
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.usecase.AnalyzeKaraokePitchUseCase
import com.kintmin.domain.karaoke_pitch.usecase.GetKaraokePitchStatusUseCase
import com.kintmin.presentation.port.playback.KaraokePlayer
import com.kintmin.presentation.ui.karaoke_pitch.navigation.KaraokePitchScreenRoute
import com.kintmin.presentation.ui.karaoke_pitch_edit.navigation.KaraokePitchEditScreenRoute
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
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
class KaraokePitchViewModelTest {

    private val aggregate = mockk<PlaylistTrackAggregate>(relaxed = true) {
        every { audioMedia.name } returns "제목"
        every { audioMedia.audioFile } returns AudioFile.App("song.m4a")
        every { audioMedia.lyricFileFullPath } returns null
        every { audioMedia.audioDuration } returns 240.seconds
    }

    private val details = MutableStateFlow(listOf(aggregate))
    private val analysis = MutableSharedFlow<KaraokePitchProgress>()
    private val karaokePlayer = mockk<KaraokePlayer>(relaxed = true)

    private fun viewModel() = KaraokePitchViewModel(
        savedStateHandle = SavedStateHandle(),
        fetchAudioMediaDetailFlowUseCase = mockk<FetchAudioMediaDetailFlowUseCase> {
            every { this@mockk.invoke(any()) } returns details
        },
        getParsedLyricsUseCase = mockk(relaxed = true),
        getKaraokePitchStatusUseCase = mockk<GetKaraokePitchStatusUseCase> {
            coEvery { this@mockk.invoke(any()) } returns KaraokePitchStatus.Analyzed(listOf(PitchNote(1_000, 1_600, 64)))
        },
        analyzeKaraokePitchUseCase = mockk<AnalyzeKaraokePitchUseCase> {
            every { this@mockk.invoke(any(), any()) } returns analysis
        },
        karaokePlayer = karaokePlayer,
        playbackController = mockk(relaxed = true),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // 라우트 역직렬화가 android.os.Bundle 을 거쳐 호스트 테스트의 스텁에서 터진다.
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            any<SavedStateHandle>().toRoute(KaraokePitchScreenRoute::class, any())
        } returns KaraokePitchScreenRoute(3)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    @Test
    // runTest 는 Main 의 스케줄러를 함께 써, 끝날 때 위치 폴링의 무한 루프를 끝까지 돌리려다 멈추지 않는다
    fun `음표 편집으로 가면 멈춘 자리와 소리 크기를 넘긴다`() = runBlocking {
        val viewModel = viewModel()
        viewModel.sendIntent(KaraokePitchIntent.OnChangeGuideVolume(0.2f))
        viewModel.sendIntent(KaraokePitchIntent.OnChangeOriginalVolume(0.7f))
        every { karaokePlayer.isPlaying } returns true
        every { karaokePlayer.currentPositionMs } returns 83_000

        viewModel.sendIntent(KaraokePitchIntent.OnClickNoteEdit)

        assertEquals(
            KaraokePitchEvent.NavigateToNoteEdit(
                KaraokePitchEditScreenRoute(audioMediaId = 3, positionMs = 83_000, guideVolume = 0.2f, originalVolume = 0.7f),
            ),
            viewModel.eventFlow.first(),
        )
        verify { karaokePlayer.pause() }
    }

    @Test
    fun `분석하는 사이 곡의 소리가 바뀌면 분석을 버리고 새 소리를 튼다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(KaraokePitchIntent.OnClickAnalyze)
        assertEquals(1, analysis.subscriptionCount.value)

        details.value = listOf(
            mockk(relaxed = true) {
                every { audioMedia.audioFile } returns AudioFile.App("new.m4a")
                every { audioMedia.lyricFileFullPath } returns null
                every { audioMedia.audioDuration } returns 100.seconds
            },
        )

        assertEquals(0, analysis.subscriptionCount.value)

        viewModel.sendIntent(KaraokePitchIntent.OnClickPlayPause)
        verify { karaokePlayer.play("new.m4a", any(), 0) }
    }
}
