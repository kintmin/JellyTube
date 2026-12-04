package com.kintmin.presentation.ui.fullscreen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.domain.app_setting.FullscreenPlacement
import com.kintmin.presentation.animation.PlaybackPollingEffect
import com.kintmin.presentation.platform.ImmersiveLandscapeEffect
import com.kintmin.presentation.platform.KeepScreenOnEffect
import com.kintmin.presentation.platform.RainEffectSurface
import com.kintmin.presentation.platform.rememberBatteryState
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.AudioArtwork
import com.kintmin.presentation.ui.fullscreen.chrome.FullscreenChromeView
import com.kintmin.presentation.ui.fullscreen.disc.FullscreenDiscView
import com.kintmin.presentation.ui.fullscreen.edit.FullscreenEditChromeView
import com.kintmin.presentation.ui.fullscreen.glass.rememberGlassPlateRegistry
import com.kintmin.presentation.ui.fullscreen.panels.FullscreenPanelsView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FullscreenScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<FullscreenViewModel>()
    val data by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()

    FullscreenScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is FullscreenEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }
}

@Composable
fun FullscreenScreen(
    navigateToBack: () -> Unit,
    data: FullscreenUiState,
    sendIntent: (FullscreenIntent) -> Unit,
) {
    PlaybackPollingEffect { sendIntent(FullscreenIntent.OnRefresh) }
    ImmersiveLandscapeEffect()
    KeepScreenOnEffect(enabled = shouldKeepFullscreenAwake(data.isPlaying, rememberBatteryState()))
    // 편집 중의 뒤로 가기는 화면을 나가지 않고 편집만 끝낸다.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = data.isEditing,
    ) {
        sendIntent(FullscreenIntent.OnClickEditDone)
    }

    val glassRegistry = rememberGlassPlateRegistry()
    var screen by remember { mutableStateOf(IntSize.Zero) }
    var coverAspect by remember { mutableFloatStateOf(1f) }
    var isEffectUnavailable by remember { mutableStateOf(false) }
    val shift = rememberBurnInShift()
    val density = LocalDensity.current
    val screenAspect = if (screen.height == 0) 1f else screen.width / screen.height.toFloat()
    val cover = FullscreenPlacement.clampCover(data.layout.cover, screenAspect, coverAspect)
    val interact = { sendIntent(FullscreenIntent.OnInteract) }

    // 표면이 시스템 바 밑까지 깔려야 한다. 조작부만 안전 영역 안으로 들인다.
    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0)) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onSizeChanged { screen = it },
        ) {
            if (isEffectUnavailable) {
                AudioArtwork(imageFileFullPath = data.coverImagePath, modifier = Modifier.fillMaxSize())
            } else {
                RainEffectSurface(
                    coverImagePath = data.coverImagePath,
                    cover = cover,
                    shiftX = if (screen.width == 0) 0f else with(density) { shift.x.toPx() } / screen.width,
                    shiftY = if (screen.height == 0) 0f else with(density) { shift.y.toPx() } / screen.height,
                    glass = glassRegistry.toGlass(screen),
                    onCoverAspect = { coverAspect = it },
                    onUnavailable = { isEffectUnavailable = true },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            EmptyAreaGestures(
                isEditing = data.isEditing,
                onTap = { sendIntent(FullscreenIntent.OnTapEmptyArea) },
                onTransform = { dx, dy, zoomBy ->
                    if (screen.width == 0 || screen.height == 0) return@EmptyAreaGestures
                    val moved = FullscreenPlacement.moveCover(
                        cover = cover,
                        dx = dx / screen.width,
                        dy = dy / screen.height,
                        zoomBy = zoomBy,
                        screenAspect = screenAspect,
                        coverAspect = coverAspect,
                    )
                    sendIntent(FullscreenIntent.OnChangeLayout(data.layout.copy(cover = moved)))
                },
                onTransformEnd = { sendIntent(FullscreenIntent.OnFinishLayoutChange) },
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(shift.x, shift.y),
            ) {
                FullscreenPanelsView(
                    data = data,
                    screen = screen,
                    glassRegistry = glassRegistry,
                    sendIntent = sendIntent,
                    onInteract = interact,
                )
                AnimatedVisibility(visible = data.showsDisc, enter = fadeIn(), exit = fadeOut()) {
                    FullscreenDiscView(
                        tracks = data.tracks,
                        currentIndex = data.currentTrackIndex,
                        glassRegistry = glassRegistry,
                        onSelectTrack = { sendIntent(FullscreenIntent.OnSelectTrack(it)) },
                        onInteract = interact,
                    )
                }
            }

            AnimatedVisibility(
                visible = data.isChromeVisible && !data.isEditing,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.safeDrawingPadding(),
            ) {
                FullscreenChromeView(
                    onClickBack = navigateToBack,
                    onClickEdit = { sendIntent(FullscreenIntent.OnClickEdit) },
                    modifier = Modifier.observeInteraction(interact),
                )
            }
            if (data.isEditing) {
                FullscreenEditChromeView(
                    pinsLyrics = data.layout.pinsLyrics,
                    pinsPlaybackBar = data.layout.pinsPlaybackBar,
                    pinsDisc = data.layout.pinsDisc,
                    onTogglePin = { sendIntent(FullscreenIntent.OnTogglePin(it)) },
                    onClickDone = { sendIntent(FullscreenIntent.OnClickEditDone) },
                    modifier = Modifier.safeDrawingPadding(),
                )
            }
        }
    }
}

/**
 * 조작부가 아닌 빈 곳. 평소에는 누르면 조작부를 띄우거나 걷고, 편집 중에는 끌고 벌려 표지를 맞춘다.
 * 표지 위치는 손을 뗄 때 저장한다.
 */
@Composable
private fun EmptyAreaGestures(
    isEditing: Boolean,
    onTap: () -> Unit,
    onTransform: (dxPx: Float, dyPx: Float, zoomBy: Float) -> Unit,
    onTransformEnd: () -> Unit,
) {
    val tap by rememberUpdatedState(onTap)
    val transform by rememberUpdatedState(onTransform)
    val transformEnd by rememberUpdatedState(onTransformEnd)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isEditing) {
                if (!isEditing) {
                    detectTapGestures(onTap = { tap() })
                    return@pointerInput
                }
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pan = event.calculatePan()
                        val zoom = event.calculateZoom()
                        if (pan.x != 0f || pan.y != 0f || zoom != 1f) transform(pan.x, pan.y, zoom)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    transformEnd()
                }
            },
    )
}

/** 조작부를 만지는 동안 사라지지 않게 알린다. 누르기를 가로채지 않고 지켜보기만 한다. */
internal fun Modifier.observeInteraction(onInteract: () -> Unit): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial)
            onInteract()
        }
    }
}

@Preview
@Composable
private fun FullscreenScreenPreview() {
    JellyTubeTheme {
        Box(modifier = Modifier.height(390.dp)) {
            FullscreenScreen(navigateToBack = {}, data = FullscreenUiState.getMock(), sendIntent = {})
        }
    }
}
