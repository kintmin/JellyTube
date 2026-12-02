package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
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
import com.kintmin.presentation.ui.thumbnail_edit.dialog.ThumbnailEditExitDialog
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailCanvasSizeLabel
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailEraserSettingsPanel
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailLayerSettingsPanel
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
    var isShowExitDialog by remember { mutableStateOf(false) }

    val onBackPressed = {
        if (data.isDirty) isShowExitDialog = true else navigateToBack()
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = data.isDirty,
    ) {
        isShowExitDialog = true
    }

    ThumbnailEditExitDialog(
        isShow = isShowExitDialog,
        onDismiss = { isShowExitDialog = false },
        onConfirmExit = navigateToBack,
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = "썸네일 편집",
                onClickBack = onBackPressed,
                actions = {
                    IconButton(
                        onClick = { sendIntent(ThumbnailEditIntent.OnClickUndo) },
                        enabled = data.canUndo,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "되돌리기",
                        )
                    }
                    IconButton(
                        onClick = { sendIntent(ThumbnailEditIntent.OnClickRedo) },
                        enabled = data.canRedo,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "다시하기",
                        )
                    }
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

            var topInsetPx by remember { mutableFloatStateOf(0f) }
            var bottomInsetPx by remember { mutableFloatStateOf(0f) }

            val viewport = rememberThumbnailViewportState()
            val cropState = rememberThumbnailCropState()
            val drawingState = rememberThumbnailDrawingState()
            val layerTransformState = rememberThumbnailLayerTransformState()

            // 도구를 쓰는 동안만 조작부가 비켜선다. 손을 떼면 돌아오므로 읽거나 누를 때는 늘
            // 또렷하다 — 임의의 사진 위에서 대비가 깨지지 않는다.
            val isUsingTool = drawingState.isDrawing ||
                cropState.activeHandle != null ||
                layerTransformState.isActive
            val chromeAlpha = animateFloatAsState(
                targetValue = if (isUsingTool) CHROME_ALPHA_WHILE_USING_TOOL else 1f,
                animationSpec = tween(
                    durationMillis = if (isUsingTool) 200 else 400,
                    easing = if (isUsingTool) FastOutLinearInEasing else LinearOutSlowInEasing,
                ),
                label = "조작부 투명도",
            )

            ThumbnailCanvasView(
                document = data.document,
                images = data.images,
                modifier = Modifier.fillMaxSize(),
                viewport = viewport,
                // 도구가 없으면 한 손가락이 할 일이 없다. 그때는 캔버스가 받는다.
                allowOneFingerPan = data.tool == null,
                onBaked = { drawingState.clearPending() },
                erasesInProgress = {
                    if (data.tool == ThumbnailTool.Erase) {
                        drawingState.strokesInProgress(widthPx = data.eraserStyle.widthPx)
                    } else {
                        emptyList()
                    }
                },
            ) {
                ThumbnailToolOverlay(
                    tool = data.tool,
                    document = data.document,
                    viewport = viewport,
                    cropState = cropState,
                    drawingState = drawingState,
                    layerTransformState = layerTransformState,
                    selectedLayerIndex = data.selectedLayerIndex,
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
                    onStrokeBlocked = { sendIntent(ThumbnailEditIntent.OnStrokeBlocked) },
                    onSelectLayer = { sendIntent(ThumbnailEditIntent.OnSelectLayer(it)) },
                    onLayerTransformed = { index, dstRect ->
                        sendIntent(ThumbnailEditIntent.OnLayerTransformed(index = index, dstRect = dstRect))
                    },
                )
            }

            // 늘 떠 있는 것끼리 한 자리에 담는다 — 캔버스가 비켜 있어야 하는 높이를 한 번에 잰다.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = chromeAlpha.value }
                    .onSizeChanged { topInsetPx = it.height.toFloat() },
            ) {
                ThumbnailCanvasSizeLabel(
                    widthPx = data.document.canvasWidthPx,
                    heightPx = data.document.canvasHeightPx,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                FilledTonalIconButton(
                    onClick = { viewport.fitToVisibleArea() },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Icon(imageVector = Icons.Rounded.FitScreen, contentDescription = "전체 맞춤")
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer { alpha = chromeAlpha.value },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (data.tool) {
                    ThumbnailTool.Pen -> ThumbnailPenSettingsPanel(
                        style = data.penStyle,
                        onStyleChange = { sendIntent(ThumbnailEditIntent.OnChangePenStyle(it)) },
                    )

                    ThumbnailTool.Erase -> ThumbnailEraserSettingsPanel(
                        style = data.eraserStyle,
                        canvasScale = { viewport.scale },
                        onStyleChange = { sendIntent(ThumbnailEditIntent.OnChangeEraserStyle(it)) },
                    )

                    ThumbnailTool.Layer -> {
                        val index = data.selectedLayerIndex
                        ThumbnailLayerSettingsPanel(
                            layers = data.document.imageLayers,
                            selectedIndex = index,
                            images = data.images,
                            onSelectLayer = { sendIntent(ThumbnailEditIntent.OnSelectLayer(it)) },
                            onMoveLayer = { from, to ->
                                sendIntent(ThumbnailEditIntent.OnMoveLayer(from = from, to = to))
                            },
                            onLayerChange = { layer ->
                                index?.let {
                                    sendIntent(ThumbnailEditIntent.OnChangeLayer(index = it, layer = layer))
                                }
                            },
                            onDeleteLayer = {
                                index?.let { sendIntent(ThumbnailEditIntent.OnDeleteLayer(it)) }
                            },
                        )
                    }

                    ThumbnailTool.Crop, null -> Unit
                }

                ThumbnailToolBar(
                    tool = data.tool,
                    onSelectTool = { sendIntent(ThumbnailEditIntent.OnSelectTool(it)) },
                    onClickAddImage = onClickAddImage,
                    // 도구 설정 패널은 재지 않는다. 열릴 때마다 캔버스가 줄면 편집할 자리가 좁아진다.
                    modifier = Modifier.onSizeChanged { bottomInsetPx = it.height.toFloat() },
                )
            }

            LaunchedEffect(topInsetPx, bottomInsetPx) {
                viewport.setInsets(topPx = topInsetPx, bottomPx = bottomInsetPx)
            }
        }
    }
}

/** 비켜선 조작부가 얼마나 남는지. 아래에 무엇이 있는지는 보이고, 거기 있다는 것도 보인다. */
private const val CHROME_ALPHA_WHILE_USING_TOOL = 0.3f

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
