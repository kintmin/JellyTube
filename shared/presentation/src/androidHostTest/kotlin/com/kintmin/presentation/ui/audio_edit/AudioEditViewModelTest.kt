package com.kintmin.presentation.ui.audio_edit

import com.kintmin.domain.audio_media.model.AudioFile
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.audio_edit.model.AudioEditClip
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.audio_edit.usecase.FetchAudioEditTimelineUseCase
import com.kintmin.domain.audio_edit.usecase.MeasureAudioDurationUseCase
import com.kintmin.domain.audio_edit.usecase.ObserveAudioEditSavingUseCase
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.presentation.ui.audio_edit.navigation.AudioEditScreenRoute
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import com.kintmin.domain.audio_edit.usecase.SaveAudioEditDraftUseCase
import com.kintmin.domain.audio_edit.usecase.RevertAudioEditUseCase
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.domain.audio_media.model.AudioMedia
import kotlinx.datetime.LocalDateTime
import io.mockk.coVerify
import io.mockk.verify
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AudioEditViewModelTest {

    private val aggregate = mockk<PlaylistTrackAggregate>(relaxed = true) {
        every { audioMedia.name } returns "제목3"
        // 비워 두면 파형 추출을 건너뛴다
        every { audioMedia.audioFile } returns AudioFile.App("")
        every { audioMedia.editedAudioFileFullPath } returns null
        every { audioMedia.lyricFileFullPath } returns null
    }

    private val details = MutableStateFlow(listOf(aggregate))
    private val saveDraft = mockk<SaveAudioEditDraftUseCase>()
    private val revertAudioEdit = mockk<RevertAudioEditUseCase>()
    private val playbackController = mockk<PlaybackController>(relaxed = true)

    private val cut = AudioEditTimeline(
        originDurationMs = ORIGIN_DURATION_MS,
        clips = listOf(AudioEditClip(sourceStartMs = 0, sourceEndMs = 60_000, positionMs = 0)),
        endMs = 60_000,
    )

    private fun viewModel(savedTimeline: AudioEditTimeline?, isSaving: Boolean = false) = AudioEditViewModel(
        savedStateHandle = SavedStateHandle(),
        fetchAudioMediaDetailFlowUseCase = mockk<FetchAudioMediaDetailFlowUseCase> {
            every { this@mockk.invoke(any()) } returns details
        },
        extractAudioWaveformUseCase = mockk(relaxed = true),
        fetchAudioEditTimelineUseCase = mockk<FetchAudioEditTimelineUseCase> {
            coEvery { this@mockk.invoke(any()) } returns Result.success(savedTimeline)
        },
        measureAudioDurationUseCase = mockk<MeasureAudioDurationUseCase> {
            coEvery { this@mockk.invoke(any()) } returns Result.success(ORIGIN_DURATION_MS)
            coEvery { this@mockk.invoke("new.m4a") } returns Result.success(ORIGIN_DURATION_MS / 2)
        },
        observeAudioEditSavingUseCase = mockk<ObserveAudioEditSavingUseCase> {
            every { this@mockk.invoke(any()) } returns flowOf(isSaving)
        },
        reserveAudioEditSaveUseCase = mockk(relaxed = true),
        releaseAudioEditSaveUseCase = mockk(relaxed = true),
        saveAudioEditDraftUseCase = saveDraft,
        revertAudioEditUseCase = revertAudioEdit,
        executeAudioEditSave = mockk(relaxed = true),
        audioPreviewPlayer = mockk(relaxed = true),
        playbackController = playbackController,
        notificationNotice = mockk(relaxed = true),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // 라우트 역직렬화가 android.os.Bundle 을 거쳐 호스트 테스트의 스텁에서 터진다.
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            any<SavedStateHandle>().toRoute(AudioEditScreenRoute::class, any())
        } returns AudioEditScreenRoute(3)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    @Test
    fun `다시 받은 원본과 길이가 어긋난 편집 상태도 그 배치로 시작한다`() {
        val saved = AudioEditTimeline(
            originDurationMs = ORIGIN_DURATION_MS - 500,
            clips = listOf(AudioEditClip(sourceStartMs = 0, sourceEndMs = 60_000, positionMs = 0)),
            endMs = 60_000,
        )

        val state = viewModel(savedTimeline = saved).uiState.value

        assertEquals(saved.clips, state.timeline.clips)
        assertEquals(ORIGIN_DURATION_MS, state.timeline.originDurationMs)
    }

    @Test
    fun `다시 받은 원본이 짧아 조각이 다 버려지면 처음 상태로 연다`() {
        val saved = AudioEditTimeline(
            originDurationMs = ORIGIN_DURATION_MS * 3,
            clips = listOf(AudioEditClip(sourceStartMs = 300_000, sourceEndMs = 400_000, positionMs = 0)),
            endMs = 100_000,
        )

        val state = viewModel(savedTimeline = saved).uiState.value

        assertEquals(AudioEditTimeline.initial(ORIGIN_DURATION_MS), state.timeline)
    }

    @Test
    fun `여는 동안 원본이 다른 소리로 바뀌면 새 길이로 다시 연다`() {
        val viewModel = viewModel(savedTimeline = null)

        details.value = listOf(mockk(relaxed = true) { every { audioMedia.audioFile } returns AudioFile.App("new.m4a") })

        assertEquals(AudioEditTimeline.initial(ORIGIN_DURATION_MS / 2), viewModel.uiState.value.timeline)
    }

    @Test
    fun `기기로 옮긴 것은 같은 소리라 편집하던 배치를 지킨다`() {
        val viewModel = viewModel(savedTimeline = null)
        viewModel.sendIntent(AudioEditIntent.OnTimelineEndChanged(80_000))
        val edited = viewModel.uiState.value.timeline

        details.value = listOf(mockk(relaxed = true) { every { audioMedia.audioFile } returns AudioFile.Device("content://1") })

        assertEquals(edited, viewModel.uiState.value.timeline)
    }

    @Test
    fun `임시 저장하면 나갈 때 잃을 것이 없다`() {
        coEvery { saveDraft(3, any()) } returns Result.success(Unit)
        val viewModel = viewModel(savedTimeline = cut)
        viewModel.sendIntent(AudioEditIntent.OnTimelineEndChanged(80_000))
        assertTrue(viewModel.uiState.value.isDirty)

        viewModel.sendIntent(AudioEditIntent.OnSaveDraft(isExiting = false))

        assertFalse(viewModel.uiState.value.isDirty)
        coVerify { saveDraft(3, viewModel.uiState.value.timeline) }
    }

    @Test
    fun `렌더 중에는 임시 저장도 되돌리기도 할 수 없다`() {
        val viewModel = viewModel(savedTimeline = cut, isSaving = true)
        viewModel.sendIntent(AudioEditIntent.OnTimelineEndChanged(80_000))

        assertFalse(viewModel.uiState.value.canSaveDraft)
        assertFalse(viewModel.uiState.value.canRevert)
    }

    @Test
    fun `원본으로 되돌리면 배치가 처음으로 돌아가고 재생 목록의 곡도 원본으로 바뀐다`() {
        val original = AudioMedia(
            id = 3, source = "", name = "", artist = "", description = "", audioDuration = null,
            audioFile = AudioFile.App("/origin.m4a"), imageFileFullPath = null,
            createdTime = LocalDateTime(2026, 1, 1, 0, 0),
        )
        coEvery { revertAudioEdit(3) } returns Result.success(original)
        val viewModel = viewModel(savedTimeline = cut)

        viewModel.sendIntent(AudioEditIntent.OnConfirmRevert)

        val state = viewModel.uiState.value
        assertEquals(AudioEditTimeline.initial(ORIGIN_DURATION_MS), state.timeline)
        assertFalse(state.isDirty)
        assertFalse(state.canRevert)
        verify { playbackController.tryReplaceMediaItem(3, any()) }
    }

    private companion object {
        const val ORIGIN_DURATION_MS = 200_000L
    }
}
