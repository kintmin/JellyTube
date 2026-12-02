package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.platform.rememberImagePicker
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.DetailTopAppBar
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailCanvasView
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailToolOverlay
import com.kintmin.presentation.ui.thumbnail_edit.canvas.rememberThumbnailCropState
import com.kintmin.presentation.ui.thumbnail_edit.canvas.rememberThumbnailDrawingState
import com.kintmin.presentation.ui.thumbnail_edit.canvas.rememberThumbnailLayerTransformState
import com.kintmin.presentation.ui.thumbnail_edit.canvas.rememberThumbnailViewportState
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailCanvasSizeLabel
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailEraserSettingsPanel
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailPenSettingsPanel
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailTool
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailToolBar
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ThumbnailEditScreen(
    navigateToBack: () -> Unit,
) {
    val viewModel = koinViewModel<ThumbnailEditViewModel>()

    val data by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    val imagePicker = rememberImagePicker { imageData ->
        viewModel.sendIntent(ThumbnailEditIntent.OnPickImage(imageData))
    }

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is ThumbnailEditEvent.ShowToast -> toaster.show(event.message)
                ThumbnailEditEvent.NavigateToBack -> navigateToBack()
            }
        }
    }

    ThumbnailEditScreen(
        data = data,
        navigateToBack = navigateToBack,
        onClickAddImage = { imagePicker.launch() },
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun ThumbnailEditScreen(
    data: ThumbnailEditUiState,
    navigateToBack: () -> Unit,
    onClickAddImage: () -> Unit,
    sendIntent: (ThumbnailEditIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = "썸네일 편집",
                onClickBack = navigateToBack,
                actions = {
                    TextButton(
                        onClick = { sendIntent(ThumbnailEditIntent.OnClickSave) },
                        enabled = !data.isLoading && !data.isSaving,
                    ) {
                        Text(text = if (data.isSaving) "저장 중" else "저장")
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (data.isLoading) {
                CircularProgressIndicator()
                return@Box
            }

            val viewport = rememberThumbnailViewportState()
            val cropState = rememberThumbnailCropState()
            val drawingState = rememberThumbnailDrawingState()
            val layerTransformState = rememberThumbnailLayerTransformState()

            ThumbnailCanvasView(
                document = data.document,
                images = data.images,
                modifier = Modifier.fillMaxSize(),
                viewport = viewport,
            ) {
                ThumbnailToolOverlay(
                    tool = data.tool,
                    document = data.document,
                    viewport = viewport,
                    cropState = cropState,
                    drawingState = drawingState,
                    layerTransformState = layerTransformState,
                    layerTarget = data.layerTarget,
                    penStyle = data.penStyle,
                    eraserStyle = data.eraserStyle,
                    onCropped = { bounds ->
                        sendIntent(
                            ThumbnailEditIntent.OnCropped(
                                left = bounds.left,
                                top = bounds.top,
                                right = bounds.right,
                                bottom = bounds.bottom,
                            )
                        )
                    },
                    onPenStrokeDrawn = { sendIntent(ThumbnailEditIntent.OnPenStrokeDrawn(it)) },
                    onEraseStrokeDrawn = { sendIntent(ThumbnailEditIntent.OnEraseStrokeDrawn(it)) },
                    onSelectLayer = { sendIntent(ThumbnailEditIntent.OnSelectLayer(it)) },
                    onLayerTransformed = { index, dstRect ->
                        sendIntent(ThumbnailEditIntent.OnLayerTransformed(index = index, dstRect = dstRect))
                    },
                )
            }

            ThumbnailCanvasSizeLabel(
                widthPx = data.document.canvasWidthPx,
                heightPx = data.document.canvasHeightPx,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            Column(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (data.tool) {
                    ThumbnailTool.Pen -> ThumbnailPenSettingsPanel(
                        style = data.penStyle,
                        onStyleChange = { sendIntent(ThumbnailEditIntent.OnChangePenStyle(it)) },
                    )

                    ThumbnailTool.Erase -> ThumbnailEraserSettingsPanel(
                        style = data.eraserStyle,
                        layerTarget = data.layerTarget,
                        imageLayerCount = data.document.imageLayers.size,
                        onStyleChange = { sendIntent(ThumbnailEditIntent.OnChangeEraserStyle(it)) },
                        onSelectLayer = { sendIntent(ThumbnailEditIntent.OnSelectLayer(it)) },
                    )

                    ThumbnailTool.Crop, ThumbnailTool.Layer, null -> Unit
                }

                ThumbnailToolBar(
                    tool = data.tool,
                    canUndo = data.canUndo,
                    canRedo = data.canRedo,
                    onSelectTool = { sendIntent(ThumbnailEditIntent.OnSelectTool(it)) },
                    onClickAddImage = onClickAddImage,
                    onClickUndo = { sendIntent(ThumbnailEditIntent.OnClickUndo) },
                    onClickRedo = { sendIntent(ThumbnailEditIntent.OnClickRedo) },
                    onClickFitToScreen = { viewport.fitToContainer() },
                )
            }
        }
    }
}

@Preview
@Composable
private fun ThumbnailEditScreenPreview() {
    JellyTubeTheme {
        ThumbnailEditScreen(
            data = ThumbnailEditUiState.getMock(),
            navigateToBack = {},
            onClickAddImage = {},
            sendIntent = {},
        )
    }
}
