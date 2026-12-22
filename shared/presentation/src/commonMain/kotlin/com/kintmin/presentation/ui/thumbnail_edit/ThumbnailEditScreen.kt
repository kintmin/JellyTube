package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.presentation.component.EditMoreMenu
import com.kintmin.presentation.component.dialog.EditExitDialog
import com.kintmin.presentation.component.dialog.rememberSaveWithStoragePermission
import com.kintmin.designsystem.component.JellyTubeChipDefaults
import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.presentation.component.core.top_app_bar.BackNavigationIconButton
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.platform.device.prefersStylusOnlyDrawing
import com.kintmin.presentation.platform.picker.rememberImagePicker
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.platform.screen.windowSize
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailCanvasView
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailPixelSource
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailToolOverlay
import com.kintmin.presentation.ui.thumbnail_edit.canvas.detectThumbnailCanvasTouch
import com.kintmin.presentation.ui.thumbnail_edit.canvas.rememberThumbnailCropState
import com.kintmin.presentation.ui.thumbnail_edit.canvas.rememberThumbnailDrawingState
import com.kintmin.presentation.ui.thumbnail_edit.canvas.rememberThumbnailEyedropperState
import com.kintmin.presentation.ui.thumbnail_edit.canvas.rememberThumbnailLayerTransformState
import com.kintmin.presentation.ui.thumbnail_edit.canvas.rememberThumbnailViewportState
import com.kintmin.presentation.ui.thumbnail_edit.dialog.ThumbnailEditRevertDialog
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailCanvasSizeLabel
import com.kintmin.presentation.ui.thumbnail_edit.tool.ThumbnailColorTarget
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
        if (prefersStylusOnlyDrawing()) viewModel.sendIntent(ThumbnailEditIntent.OnStylusDetected)
    }

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is ThumbnailEditEvent.ShowToast -> toaster.show(event.message)
                ThumbnailEditEvent.NavigateToBack -> navigateToBack()
                ThumbnailEditEvent.OpenImagePicker -> imagePicker.launch()
            }
        }
    }

    val saveToDevice = rememberSaveWithStoragePermission {
        viewModel.sendIntent(ThumbnailEditIntent.OnClickSaveToDevice)
    }

    ThumbnailEditScreen(
        data = data,
        navigateToBack = navigateToBack,
        onClickSaveToDevice = saveToDevice,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun ThumbnailEditScreen(
    data: ThumbnailEditUiState,
    navigateToBack: () -> Unit,
    onClickSaveToDevice: () -> Unit,
    sendIntent: (ThumbnailEditIntent) -> Unit,
) {
    var isShowExitDialog by remember { mutableStateOf(false) }
    var isShowRevertDialog by remember { mutableStateOf(false) }

    // 저장 중에 나가면 그림과 문서 중 한쪽만 저장된 채 끊긴다. 끝날 때까지 뒤로가기를 삼킨다.
    val onBackPressed = {
        when {
            data.isSaving -> Unit
            data.isDirty -> isShowExitDialog = true
            else -> navigateToBack()
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = data.isDirty || data.isSaving,
    ) {
        if (!data.isSaving) isShowExitDialog = true
    }

    EditExitDialog(
        isShow = isShowExitDialog,
        onDismiss = { isShowExitDialog = false },
        onDiscard = navigateToBack,
        onSave = { sendIntent(ThumbnailEditIntent.OnSaveDraft(isExiting = true)) },
        isSaveEnabled = data.canSaveDraft,
        saveText = "임시 저장",
    )
    ThumbnailEditRevertDialog(
        isShow = isShowRevertDialog,
        isPlaylist = data.isPlaylist,
        onDismiss = { isShowRevertDialog = false },
        onConfirmRevert = { sendIntent(ThumbnailEditIntent.OnConfirmRevert) },
    )

    val editActions = @Composable {
        EditActions(data = data, sendIntent = sendIntent)
        EditMoreMenu(
            canSaveDraft = data.canSaveDraft,
            canRevert = data.canRevert,
            onClickSaveDraft = { sendIntent(ThumbnailEditIntent.OnSaveDraft(isExiting = false)) },
            onClickRevert = { isShowRevertDialog = true },
            canSaveToDevice = data.canSaveToDevice,
            onClickSaveToDevice = onClickSaveToDevice,
        )
    }

    // 가로에서는 모자라는 것이 높이다. 조작부를 위아래에서 걷어 옆으로 띄운다.
    val windowSize = windowSize()
    val isLandscape = windowSize.width > windowSize.height

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (!isLandscape) {
                DetailTopAppBar(
                    title = "썸네일 편집",
                    onClickBack = onBackPressed,
                    actions = { editActions() },
                )
            }
        },
        // 눕히면 카메라 구멍이 옆 가장자리로 온다. 띄운 도구 바가 그 밑에 깔리지 않게 한다.
        // 키보드까지 먹는다. 아래 패널에 imePadding 을 또 주면 키보드 높이가 두 번 들어간다.
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (data.isLoading) {
                CircularProgressIndicator(color = JellyTubeProgressIndicatorDefaults.color)
                return@Box
            }

            var leftInsetPx by remember { mutableFloatStateOf(0f) }
            var topInsetPx by remember { mutableFloatStateOf(0f) }
            var bottomInsetPx by remember { mutableFloatStateOf(0f) }

            val viewport = rememberThumbnailViewportState()
            val cropState = rememberThumbnailCropState()
            val drawingState = rememberThumbnailDrawingState()
            val layerTransformState = rememberThumbnailLayerTransformState()
            val eyedropperState = rememberThumbnailEyedropperState()
            val pixelSource = remember { ThumbnailPixelSource() }

            // 도구를 쓰는 동안만 조작부가 비켜선다. 손을 떼면 돌아오므로 읽거나 누를 때는 늘
            // 또렷하다 — 임의의 사진 위에서 대비가 깨지지 않는다.
            val isUsingTool = drawingState.isDrawing ||
                cropState.activeHandle != null ||
                layerTransformState.isActive ||
                eyedropperState.isActive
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
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectThumbnailCanvasTouch(
                            onTouched = { sendIntent(ThumbnailEditIntent.OnTouchCanvas) },
                            onStylus = { sendIntent(ThumbnailEditIntent.OnStylusDetected) },
                        )
                    },
                viewport = viewport,
                pixelSource = pixelSource,
                // 한 손가락이 할 일이 없으면 캔버스가 받는다.
                allowOneFingerPan = data.tool == null || data.isFingerPanOnly,
                // 펜 전용이 켜지기 전 첫 획에도 손바닥과 펜을 두 손가락 줌으로 읽지 않는다.
                yieldsToStylus = data.tool == ThumbnailTool.Pen || data.tool == ThumbnailTool.Erase,
                onBaked = { drawingState.clearPending() },
                erasesInProgress = {
                    if (data.tool == ThumbnailTool.Erase || drawingState.isErasing) {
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
                    isPickingColor = data.colorPickTarget != null,
                    isStylusOnly = data.isStylusOnly,
                    eyedropperState = eyedropperState,
                    pixelSource = pixelSource,
                    minTopPx = topInsetPx,
                    onColorPicked = { sendIntent(ThumbnailEditIntent.OnColorPicked(it)) },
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

            val sizeLabel = @Composable {
                ThumbnailCanvasSizeLabel(
                    widthPx = data.document.canvasWidthPx,
                    heightPx = data.document.canvasHeightPx,
                )
            }
            val toolBar = @Composable { modifier: Modifier ->
                ThumbnailToolBar(
                    tool = data.tool,
                    isPanelExpanded = data.isToolPanelExpanded,
                    isVertical = isLandscape,
                    onClickTool = { sendIntent(ThumbnailEditIntent.OnClickTool(it)) },
                    onClickMove = { sendIntent(ThumbnailEditIntent.OnClickMove) },
                    modifier = modifier,
                )
            }
            // 켜졌다는 것과 끄는 길을 함께 보인다. 펜이 닿기 전에는 할 말이 없다.
            val stylusOnlyChip = @Composable {
                if (data.isStylusDetected) {
                    FilterChip(
                        // 위 여백은 둥근 조작부의 바깥 여백과 같아 가로에서 둘의 가운데가 맞는다.
                        modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp),
                        selected = data.isStylusOnly,
                        onClick = { sendIntent(ThumbnailEditIntent.OnToggleStylusOnly) },
                        label = { Text("펜으로만 그리기") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Draw,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                        colors = JellyTubeChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surface),
                    )
                }
            }
            val settingsPanel = @Composable { modifier: Modifier ->
                if (data.isToolPanelExpanded) {
                    ToolSettingsPanel(
                        data = data,
                        isLandscape = isLandscape,
                        canvasScale = { viewport.scale },
                        sendIntent = sendIntent,
                        modifier = modifier,
                    )
                }
            }

            // 도구 설정 패널은 재지 않는다. 열릴 때마다 캔버스가 줄면 편집할 자리가 좁아진다.
            if (isLandscape) {
                val density = LocalDensity.current

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxHeight()
                        .graphicsLayer { alpha = chromeAlpha.value },
                ) {
                    // 뒤로가기는 세로일 때처럼 왼쪽 위 모서리다. 도구 바는 그 아래 남는 높이의 가운데에 둔다.
                    Column(modifier = Modifier.fillMaxHeight()) {
                        FloatingChrome(shape = CircleShape) {
                            BackNavigationIconButton(onClick = onBackPressed)
                        }
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            toolBar(Modifier.onSizeChanged { leftInsetPx = it.width.toFloat() })
                        }
                    }
                    // 머리 줄 아래부터 펼친다. 패널이 되돌리기와 저장을 덮지 않게 한다.
                    settingsPanel(
                        Modifier
                            .padding(top = with(density) { topInsetPx.toDp() })
                            .width(
                                if (data.isPaletteShown) LANDSCAPE_PALETTE_PANEL_WIDTH_DP.dp
                                else LANDSCAPE_PANEL_WIDTH_DP.dp
                            )
                    )
                }

                // 세로의 상단 바와 같은 자리에 같은 것을 띄운다 — 돌려도 손이 찾는 곳이 그대로다.
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(start = with(density) { leftInsetPx.toDp() })
                        .graphicsLayer { alpha = chromeAlpha.value }
                        .onSizeChanged { topInsetPx = it.height.toFloat() },
                    // 크기 표시는 버튼보다 낮다. 가운데로 맞추면 어중간하게 내려앉는다.
                    verticalAlignment = Alignment.Top,
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    sizeLabel()
                    Spacer(modifier = Modifier.weight(1f))
                    stylusOnlyChip()
                    FloatingChrome(shape = CircleShape) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            editActions()
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .graphicsLayer { alpha = chromeAlpha.value }
                        // 캔버스가 비켜 있어야 하는 높이를 여기서 잰다.
                        .onSizeChanged { topInsetPx = it.height.toFloat() },
                ) {
                    sizeLabel()
                }

                // 재는 상자 밖에 둔다. 펜이 처음 닿아 나타날 때 높이가 바뀌면 캔버스가 다시 맞춰져 튄다.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .graphicsLayer { alpha = chromeAlpha.value },
                ) {
                    stylusOnlyChip()
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer { alpha = chromeAlpha.value },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    settingsPanel(Modifier)
                    toolBar(Modifier.onSizeChanged { bottomInsetPx = it.height.toFloat() })
                }
            }

            LaunchedEffect(isLandscape, leftInsetPx, topInsetPx, bottomInsetPx) {
                viewport.isPortrait = !isLandscape
                // 돌리기 전에 잰 값이 남아 있으므로 지금 배치가 쓰는 가장자리만 넘긴다.
                if (isLandscape) {
                    viewport.setInsets(leftPx = leftInsetPx, topPx = topInsetPx, rightPx = 0f, bottomPx = 0f)
                } else {
                    viewport.setInsets(leftPx = 0f, topPx = topInsetPx, rightPx = 0f, bottomPx = bottomInsetPx)
                }
            }
        }
    }
}

@Composable
private fun EditActions(
    data: ThumbnailEditUiState,
    sendIntent: (ThumbnailEditIntent) -> Unit,
) {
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
        colors = JellyTubeButtonColors.text(),
    ) {
        Text(text = if (data.isSaving) "저장 중" else "저장")
    }
}

/** 캔버스 위에 뜬 조작부. 임의의 사진 위에서도 대비가 지켜지게 판을 깐다. */
@Composable
private fun FloatingChrome(
    shape: Shape,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.padding(8.dp),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        content = content,
    )
}

@Composable
private fun ToolSettingsPanel(
    data: ThumbnailEditUiState,
    isLandscape: Boolean,
    canvasScale: () -> Float,
    sendIntent: (ThumbnailEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (data.tool) {
        ThumbnailTool.Pen -> ThumbnailPenSettingsPanel(
            style = data.penStyle,
            recentColors = data.recentColors,
            isPaletteOpen = data.isPenPaletteOpen,
            isPicking = data.colorPickTarget == ThumbnailColorTarget.Pen,
            isLandscape = isLandscape,
            onStyleChange = { sendIntent(ThumbnailEditIntent.OnChangePenStyle(it)) },
            onTogglePalette = { sendIntent(ThumbnailEditIntent.OnTogglePenPalette) },
            onToggleEyedropper = { sendIntent(ThumbnailEditIntent.OnToggleEyedropper(ThumbnailColorTarget.Pen)) },
            modifier = modifier,
        )

        ThumbnailTool.Erase -> ThumbnailEraserSettingsPanel(
            style = data.eraserStyle,
            canvasScale = canvasScale,
            onStyleChange = { sendIntent(ThumbnailEditIntent.OnChangeEraserStyle(it)) },
            modifier = modifier,
        )

        ThumbnailTool.Layer -> {
            val index = data.selectedLayerIndex
            ThumbnailLayerSettingsPanel(
                layers = data.document.imageLayers,
                selectedIndex = index,
                images = data.images,
                backgroundArgb = data.document.backgroundArgb,
                isBackgroundSelected = data.isBackgroundSelected,
                recentColors = data.recentColors,
                isPicking = data.colorPickTarget == ThumbnailColorTarget.Background,
                isLandscape = isLandscape,
                canAddImage = data.document.canAddImageLayer,
                onSelectLayer = { sendIntent(ThumbnailEditIntent.OnSelectLayer(it)) },
                onSelectBackground = { sendIntent(ThumbnailEditIntent.OnSelectBackground) },
                onClickAddImage = { sendIntent(ThumbnailEditIntent.OnClickAddImage) },
                onBackgroundColorChange = { sendIntent(ThumbnailEditIntent.OnChangeBackgroundColor(it)) },
                onBackgroundColorFinished = { sendIntent(ThumbnailEditIntent.OnFinishBackgroundColorChange) },
                onToggleEyedropper = {
                    sendIntent(ThumbnailEditIntent.OnToggleEyedropper(ThumbnailColorTarget.Background))
                },
                onMoveLayer = { from, to ->
                    sendIntent(ThumbnailEditIntent.OnMoveLayer(from = from, to = to))
                },
                onLayerChange = { layer ->
                    index?.let {
                        sendIntent(ThumbnailEditIntent.OnChangeLayer(index = it, layer = layer))
                    }
                },
                onLayerSlide = { layer ->
                    index?.let {
                        sendIntent(ThumbnailEditIntent.OnSlideLayer(index = it, layer = layer))
                    }
                },
                onLayerSlideFinished = { sendIntent(ThumbnailEditIntent.OnFinishSlideLayer) },
                onDeleteLayer = {
                    index?.let { sendIntent(ThumbnailEditIntent.OnDeleteLayer(it)) }
                },
                modifier = modifier,
            )
        }

        ThumbnailTool.Crop, null -> Unit
    }
}

/** 가로에서 옆에 펼치는 패널의 폭. 슬라이더를 끌 만큼은 길고 캔버스를 반 넘게 가리지는 않는다. */
private const val LANDSCAPE_PANEL_WIDTH_DP = 360

/** 팔레트는 그라데이션 면과 R·G·B 줄을 나란히 둬서 높이를 아끼므로 폭이 더 든다. */
private const val LANDSCAPE_PALETTE_PANEL_WIDTH_DP = 440

/** 비켜선 조작부가 얼마나 남는지. 아래에 무엇이 있는지는 보이고, 거기 있다는 것도 보인다. */
private const val CHROME_ALPHA_WHILE_USING_TOOL = 0.3f

@Preview
@Composable
private fun ThumbnailEditScreenPreview() {
    JellyTubeTheme {
        ThumbnailEditScreen(
            data = ThumbnailEditUiState.getMock(),
            navigateToBack = {},
            onClickSaveToDevice = {},
            sendIntent = {},
        )
    }
}
