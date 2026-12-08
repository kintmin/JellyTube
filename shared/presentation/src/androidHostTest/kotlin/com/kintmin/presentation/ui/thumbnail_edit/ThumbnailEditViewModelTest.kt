package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.thumbnail_edit.model.ImportedThumbnailImage
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditSession
import com.kintmin.domain.thumbnail_edit.usecase.FetchThumbnailEditSessionUseCase
import com.kintmin.domain.thumbnail_edit.usecase.ImportThumbnailImageUseCase
import com.kintmin.presentation.platform.EncodedThumbnailImage
import com.kintmin.presentation.platform.decodeThumbnailImageBytes
import com.kintmin.presentation.platform.encodeThumbnailImage
import com.kintmin.presentation.ui.thumbnail_edit.navigation.ThumbnailEditRouteTarget
import com.kintmin.presentation.ui.thumbnail_edit.navigation.ThumbnailEditScreenRoute
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThumbnailEditViewModelTest {

    private val opened = ThumbnailEditDocument.fromBaseImage("base.webp", imageWidthPx = 512, imageHeightPx = 512)

    // 그림 경로를 비워 두면 플랫폼 디코더를 부르지 않는다.
    private fun viewModel(
        importThumbnailImageUseCase: ImportThumbnailImageUseCase = mockk(relaxed = true),
    ) = ThumbnailEditViewModel(
        savedStateHandle = SavedStateHandle(),
        fetchThumbnailEditSessionUseCase = mockk<FetchThumbnailEditSessionUseCase> {
            coEvery { this@mockk.invoke(any(), any()) } returns Result.success(
                ThumbnailEditSession(document = opened, baseImageFileNameWithExt = null, imageFullPaths = emptyMap())
            )
        },
        applyThumbnailEditUseCase = mockk(relaxed = true),
        importThumbnailImageUseCase = importThumbnailImageUseCase,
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

    private companion object {
        const val CODEC = "com.kintmin.presentation.platform.ThumbnailImageCodec_androidKt"
    }
}
