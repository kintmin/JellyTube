package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.usecase.ResetAudioMediaImageUseCase
import com.kintmin.domain.thumbnail_edit.model.ImportedThumbnailImage
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditSession
import com.kintmin.domain.thumbnail_edit.model.ThumbnailImageLayer
import com.kintmin.domain.thumbnail_edit.usecase.FetchThumbnailEditSessionUseCase
import com.kintmin.domain.thumbnail_edit.usecase.ImportThumbnailImageUseCase
import com.kintmin.domain.thumbnail_edit.usecase.SaveThumbnailEditDraftUseCase
import com.kintmin.domain.thumbnail_edit.usecase.SaveThumbnailToGalleryUseCase
import com.kintmin.presentation.ui.thumbnail_edit.canvas.renderThumbnailDocument
import com.kintmin.presentation.platform.image.EncodedThumbnailImage
import com.kintmin.presentation.platform.image.decodeThumbnailImageBytes
import com.kintmin.presentation.platform.image.encodeThumbnailImage
import com.kintmin.presentation.ui.thumbnail_edit.navigation.ThumbnailEditRouteTarget
import com.kintmin.presentation.ui.thumbnail_edit.navigation.ThumbnailEditScreenRoute
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThumbnailEditViewModelTest {

    private val opened = ThumbnailEditDocument.fromBaseImage("base.webp", imageWidthPx = 512, imageHeightPx = 512)

    // 그림 경로를 비워 두면 플랫폼 디코더를 부르지 않는다.
    private fun viewModel(
        document: ThumbnailEditDocument = opened,
        importThumbnailImageUseCase: ImportThumbnailImageUseCase = mockk(relaxed = true),
        sessions: List<ThumbnailEditSession> = listOf(session(document)),
        saveDraft: SaveThumbnailEditDraftUseCase = mockk(),
        resetAudioMediaImage: ResetAudioMediaImageUseCase = mockk(),
        saveToGallery: SaveThumbnailToGalleryUseCase = mockk(),
        fetchSession: FetchThumbnailEditSessionUseCase = mockk {
            coEvery { this@mockk.invoke(any(), any()) } returnsMany sessions.map { Result.success(it) }
        },
    ) = ThumbnailEditViewModel(
        savedStateHandle = SavedStateHandle(),
        fetchThumbnailEditSessionUseCase = fetchSession,
        applyThumbnailEditUseCase = mockk(relaxed = true),
        importThumbnailImageUseCase = importThumbnailImageUseCase,
        saveThumbnailEditDraftUseCase = saveDraft,
        saveThumbnailToGalleryUseCase = saveToGallery,
        resetAudioMediaImageUseCase = resetAudioMediaImage,
        resetPlaylistImageUseCase = mockk(),
    )

    private fun session(document: ThumbnailEditDocument?, canRestoreOriginal: Boolean = true) = ThumbnailEditSession(
        document = document,
        baseImageFileNameWithExt = null,
        imageFullPaths = emptyMap(),
        isCustomImage = false,
        canRestoreOriginal = canRestoreOriginal,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // 라우트 역직렬화가 android.os.Bundle 을 거쳐 호스트 테스트의 스텁에서 터진다.
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            any<SavedStateHandle>().toRoute(ThumbnailEditScreenRoute::class, any())
        } returns ThumbnailEditScreenRoute(ThumbnailEditRouteTarget.AudioMedia, 1)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    private fun ThumbnailEditViewModel.slideOpacity(vararg values: Float) {
        values.forEach { value ->
            val layer = uiState.value.document.imageLayers[0]
            sendIntent(ThumbnailEditIntent.OnSlideLayer(index = 0, layer = layer.copy(opacity = value)))
        }
        sendIntent(ThumbnailEditIntent.OnFinishSlideLayer)
    }

    @Test
    fun `슬라이더를 한 번 끌면 되돌리기 한 번에 끌기 전으로 돌아온다`() {
        val viewModel = viewModel()

        viewModel.slideOpacity(0.9f, 0.8f, 0.7f, 0.6f)
        assertEquals(0.6f, viewModel.uiState.value.document.imageLayers[0].opacity)

        viewModel.sendIntent(ThumbnailEditIntent.OnClickUndo)

        assertEquals(opened, viewModel.uiState.value.document)
        assertFalse(viewModel.uiState.value.canUndo)
    }

    @Test
    fun `끌기를 마치고 다시 끌면 새 단계가 된다`() {
        val viewModel = viewModel()

        viewModel.slideOpacity(0.9f, 0.8f)
        viewModel.slideOpacity(0.5f, 0.4f)
        viewModel.sendIntent(ThumbnailEditIntent.OnClickUndo)

        assertEquals(0.8f, viewModel.uiState.value.document.imageLayers[0].opacity)
    }

    @Test
    fun `그림을 넣으면 넣은 그림이 골라진다`() {
        mockkStatic(CODEC)
        try {
            val bitmap = mockk<ImageBitmap> {
                every { width } returns 100
                every { height } returns 100
            }
            coEvery { decodeThumbnailImageBytes(any(), any()) } returns bitmap
            coEvery { encodeThumbnailImage(any(), any()) } returns EncodedThumbnailImage(byteArrayOf(1), "png")
            val viewModel = viewModel(
                importThumbnailImageUseCase = mockk {
                    coEvery { this@mockk.invoke(any(), any()) } returns
                        Result.success(ImportedThumbnailImage("added.png", "/images/added.png"))
                },
            )
            viewModel.sendIntent(ThumbnailEditIntent.OnSelectBackground)

            viewModel.sendIntent(ThumbnailEditIntent.OnPickImage(byteArrayOf(0)))

            val state = viewModel.uiState.value
            assertEquals("added.png", state.document.imageLayers.last().imageFileNameWithExt)
            assertEquals(state.document.imageLayers.lastIndex, state.selectedLayerIndex)
            assertFalse(state.isBackgroundSelected)
        } finally {
            unmockkStatic(CODEC)
        }
    }

    @Test
    fun `그림을 더 넣을 수 있으면 사진을 눌러 갤러리를 연다`() = runTest {
        val viewModel = viewModel()

        viewModel.sendIntent(ThumbnailEditIntent.OnClickAddImage)

        assertEquals(ThumbnailEditEvent.OpenImagePicker, viewModel.eventFlow.first())
    }

    @Test
    fun `그림이 다 찼으면 사진을 눌러도 갤러리 대신 상한을 알린다`() = runTest {
        val full = (1 until ThumbnailEditDocument.MAX_IMAGE_LAYER_COUNT).fold(opened) { document, index ->
            document.addImageLayer(
                ThumbnailImageLayer.filling(
                    imageFileNameWithExt = "$index.png",
                    isBase = false,
                    canvasWidthPx = 512,
                    canvasHeightPx = 512,
                )
            )
        }
        val viewModel = viewModel(document = full)

        viewModel.sendIntent(ThumbnailEditIntent.OnClickAddImage)

        assertTrue(viewModel.eventFlow.first() is ThumbnailEditEvent.ShowToast)
    }

    @Test
    fun `임시 저장하면 나갈 때 잃을 것이 없고 화면은 그대로다`() = runTest {
        val saved = slot<ThumbnailEditDocument>()
        val viewModel = viewModel(
            saveDraft = mockk { coEvery { this@mockk.invoke(any(), any(), capture(saved)) } returns Result.success(Unit) },
        )
        viewModel.slideOpacity(0.5f)

        viewModel.sendIntent(ThumbnailEditIntent.OnSaveDraft(isExiting = false))

        assertEquals(viewModel.uiState.value.document, saved.captured)
        assertFalse(viewModel.uiState.value.isDirty)
        assertFalse(viewModel.uiState.value.isSaving)
        assertTrue(viewModel.eventFlow.first() is ThumbnailEditEvent.ShowToast)
    }

    @Test
    fun `나가며 임시 저장하지 못하면 편집을 쥔 채 화면에 남는다`() = runTest {
        val viewModel = viewModel(
            saveDraft = mockk {
                coEvery { this@mockk.invoke(any(), any(), any()) } returns Result.failure(IllegalStateException())
            },
        )
        viewModel.slideOpacity(0.5f)

        viewModel.sendIntent(ThumbnailEditIntent.OnSaveDraft(isExiting = true))

        assertTrue(viewModel.eventFlow.first() is ThumbnailEditEvent.ShowToast)
        assertTrue(viewModel.uiState.value.isDirty)
        assertTrue(viewModel.uiState.value.canSaveDraft)
    }

    @Test
    fun `원본으로 되돌리면 편집과 되돌리기 단계가 모두 사라지고 원본으로 다시 연다`() {
        val viewModel = viewModel(
            sessions = listOf(session(opened), session(null)),
            resetAudioMediaImage = mockk { coEvery { this@mockk.invoke(1) } returns Result.success(Unit) },
        )
        viewModel.slideOpacity(0.5f)

        viewModel.sendIntent(ThumbnailEditIntent.OnConfirmRevert)

        val state = viewModel.uiState.value
        assertEquals(ThumbnailEditDocument.empty(), state.document)
        assertFalse(state.canUndo)
        assertFalse(state.isDirty)
        assertFalse(state.canRevert)
        assertFalse(state.isLoading)
    }

    @Test
    fun `되돌릴 원본이 없으면 되돌리지 못하게 한다`() {
        val viewModel = viewModel(sessions = listOf(session(opened, canRestoreOriginal = false)))

        assertFalse(viewModel.uiState.value.canRevert)
    }

    @Test
    fun `기기에 저장하는 동안에는 화면을 닫는 일을 받지 않고 끝나면 다시 받는다`() = runTest {
        mockkStatic(CODEC, RENDERER)
        try {
            every { renderThumbnailDocument(any(), any()) } returns mockk()
            coEvery { encodeThumbnailImage(any(), any()) } returns EncodedThumbnailImage(byteArrayOf(1), "png")
            val gate = CompletableDeferred<Result<Unit>>()
            val viewModel = viewModel(
                saveToGallery = mockk { coEvery { this@mockk.invoke(any(), any()) } coAnswers { gate.await() } },
            )
            viewModel.slideOpacity(0.5f)

            viewModel.sendIntent(ThumbnailEditIntent.OnClickSaveToDevice)

            assertTrue(viewModel.uiState.value.isBusy)
            assertFalse(viewModel.uiState.value.canSave)
            assertFalse(viewModel.uiState.value.canSaveDraft)

            gate.complete(Result.success(Unit))
            viewModel.eventFlow.first()
            assertFalse(viewModel.uiState.value.isBusy)
        } finally {
            unmockkStatic(CODEC, RENDERER)
        }
    }

    @Test
    fun `그림을 들이는 사이 원본으로 되돌리면 그 그림은 버려지고 지운 편집이 살아나지 않는다`() {
        mockkStatic(CODEC)
        try {
            val bitmap = mockk<ImageBitmap> {
                every { width } returns 100
                every { height } returns 100
            }
            coEvery { decodeThumbnailImageBytes(any(), any()) } returns bitmap
            coEvery { encodeThumbnailImage(any(), any()) } returns EncodedThumbnailImage(byteArrayOf(1), "png")
            val gate = CompletableDeferred<Result<ImportedThumbnailImage>>()
            val viewModel = viewModel(
                sessions = listOf(session(opened), session(null)),
                importThumbnailImageUseCase = mockk {
                    coEvery { this@mockk.invoke(any(), any()) } coAnswers { gate.await() }
                },
                resetAudioMediaImage = mockk { coEvery { this@mockk.invoke(1) } returns Result.success(Unit) },
            )
            viewModel.sendIntent(ThumbnailEditIntent.OnPickImage(byteArrayOf(0)))
            viewModel.sendIntent(ThumbnailEditIntent.OnConfirmRevert)

            gate.complete(Result.success(ImportedThumbnailImage("added.png", "/images/added.png")))

            val state = viewModel.uiState.value
            assertEquals(ThumbnailEditDocument.empty(), state.document)
            assertFalse(state.canUndo)
        } finally {
            unmockkStatic(CODEC)
        }
    }

    @Test
    fun `되돌린 뒤 다시 불러오는 동안 들어온 편집은 지운 문서를 되살리지 않는다`() {
        val reload = CompletableDeferred<Result<ThumbnailEditSession>>()
        val viewModel = viewModel(
            fetchSession = mockk {
                coEvery { this@mockk.invoke(any(), any()) } returns Result.success(session(opened)) coAndThen { reload.await() }
            },
            resetAudioMediaImage = mockk { coEvery { this@mockk.invoke(1) } returns Result.success(Unit) },
        )
        viewModel.slideOpacity(0.5f)
        viewModel.sendIntent(ThumbnailEditIntent.OnConfirmRevert)

        viewModel.slideOpacity(0.3f)
        reload.complete(Result.success(session(null)))
        viewModel.sendIntent(ThumbnailEditIntent.OnClickUndo)

        assertEquals(ThumbnailEditDocument.empty(), viewModel.uiState.value.document)
    }

    private companion object {
        const val RENDERER = "com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailDocumentRendererKt"
        const val CODEC = "com.kintmin.presentation.platform.image.ThumbnailImageCodec_androidKt"
    }
}
