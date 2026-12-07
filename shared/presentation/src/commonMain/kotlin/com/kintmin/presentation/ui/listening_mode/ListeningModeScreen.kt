package com.kintmin.presentation.ui.listening_mode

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
import androidx.compose.runtime.State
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.domain.app_setting.ListeningModePlacement
import com.kintmin.domain.app_setting.model.ListeningModeScreenEffect
import com.kintmin.presentation.animation.PlaybackPollingEffect
import com.kintmin.presentation.platform.ImmersiveLandscapeEffect
import com.kintmin.presentation.platform.KeepScreenOnEffect
import com.kintmin.presentation.platform.RainEffectSettings
import com.kintmin.presentation.platform.RainEffectSurface
import com.kintmin.presentation.platform.rememberBatteryState
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.AudioArtwork
import com.kintmin.presentation.ui.listening_mode.chrome.ListeningModeChromeView
import com.kintmin.presentation.ui.listening_mode.disc.ListeningModeDiscView
import com.kintmin.presentation.ui.listening_mode.edit.ListeningModeEditChromeView
import com.kintmin.presentation.ui.listening_mode.effect.rememberListeningModeGlitch
import com.kintmin.presentation.ui.listening_mode.glass.rememberGlassPlateRegistry
import com.kintmin.presentation.ui.listening_mode.panels.ListeningModePanelsView
import com.kintmin.presentation.ui.listening_mode.texts.ListeningModeTextDialog
import com.kintmin.presentation.ui.listening_mode.texts.ListeningModeTextDialogTarget
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import org.koin.compose.viewmodel.koinViewModel

/** 띠가 지나갈 때 글씨가 밀리는 몫. 배경만큼 밀면 읽던 글씨가 통째로 튄다. */
private const val GLITCH_TEXT_SHIFT = 0.3f

@Composable
fun ListeningModeScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<ListeningModeViewModel>()
    val data by viewModel.uiState.collectAsState()
    val position = viewModel.position.collectAsState()
    val toaster = rememberToaster()

    ListeningModeScreen(navigateToBack = navigateToBack, data = data, position = position, sendIntent = viewModel::sendIntent)

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is ListeningModeEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }
}

@Composable
fun ListeningModeScreen(
    navigateToBack: () -> Unit,
    data: ListeningModeUiState,
    position: State<Duration>,
    sendIntent: (ListeningModeIntent) -> Unit,
) {
    PlaybackPollingEffect { sendIntent(ListeningModeIntent.OnRefresh) }
    ImmersiveLandscapeEffect()
    KeepScreenOnEffect(enabled = shouldKeepListeningModeAwake(data.isPlaying, rememberBatteryState()))
    // 편집 중의 뒤로 가기는 화면을 나가지 않고 편집만 끝낸다.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = data.isEditing,
    ) {
        sendIntent(ListeningModeIntent.OnClickEditDone)
    }

    val glassRegistry = rememberGlassPlateRegistry()
    var screen by remember { mutableStateOf(IntSize.Zero) }
    var coverAspect by remember { mutableFloatStateOf(1f) }
    var isEffectUnavailable by remember { mutableStateOf(false) }
    var isFrontEffectUnavailable by remember { mutableStateOf(false) }
    // 글씨 앞의 층을 띄울 수 없으면 화면 이펙트가 없는 것과 같다. 뒤 층이 물방울용으로 표지를 흐리지 않게 한다.
    val effects = data.layout.effects.let {
        if (isFrontEffectUnavailable) it.copy(screen = ListeningModeScreenEffect.NONE) else it
    }
    val effectSettings = RainEffectSettings.of(effects, isCameraPaused = data.isEditing)
    // 편집 중에는 끄는 글씨가 손가락 아래에서 밀리지 않게 멈춘다.
    val glitch = rememberListeningModeGlitch(
        enabled = effects.screen == ListeningModeScreenEffect.GLITCH && !isEffectUnavailable && !data.isEditing,
    )
    val shift = rememberBurnInShift()
    val density = LocalDensity.current
    val screenAspect = if (screen.height == 0) 1f else screen.width / screen.height.toFloat()
    val cover = ListeningModePlacement.clampCover(data.layout.cover, screenAspect, coverAspect)
    val interact = { sendIntent(ListeningModeIntent.OnInteract) }
    var textDialog by remember { mutableStateOf<ListeningModeTextDialogTarget?>(null) }

    // 표면이 시스템 바 밑까지 깔려야 한다. 조작부만 안전 영역 안으로 들인다.
    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0)) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onSizeChanged { screen = it },
        ) {
            val shiftX = if (screen.width == 0) 0f else with(density) { shift.x.toPx() } / screen.width
            val shiftY = if (screen.height == 0) 0f else with(density) { shift.y.toPx() } / screen.height
            if (isEffectUnavailable) {
                AudioArtwork(imageFileFullPath = data.coverImagePath, modifier = Modifier.fillMaxSize())
            } else if (data.isCoverLoaded) {
                // 표지를 읽기 전에 만들면 대체 색으로 한 번, 표지로 한 번 렌더러를 두 번 만든다.
                RainEffectSurface(
                    coverImagePath = data.coverImagePath,
                    cover = cover,
                    shiftX = shiftX,
                    shiftY = shiftY,
                    glass = glassRegistry.toGlass(screen),
                    settings = effectSettings,
                    isFront = false,
                    glitch = null,
                    onCoverAspect = { coverAspect = it },
                    onUnavailable = { isEffectUnavailable = true },
                    modifier = Modifier.fillMaxSize(),
                )
                // 화면 이펙트가 없으면 층을 두지 않는다. 투명해도 남아 있으면 OS 가 매 프레임 합성한다.
                // 트리에서는 누르기를 받는 Compose 아래에 두고, 합성만 글씨 위로 올린다.
                if (effects.screen != ListeningModeScreenEffect.NONE) {
                    RainEffectSurface(
                        coverImagePath = data.coverImagePath,
                        cover = cover,
                        shiftX = shiftX,
                        shiftY = shiftY,
                        glass = emptyList(),
                        settings = effectSettings,
                        isFront = true,
                        glitch = glitch,
                        onCoverAspect = {},
                        onUnavailable = { isFrontEffectUnavailable = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            EmptyAreaGestures(
                isEditing = data.isEditing,
                onTap = { sendIntent(ListeningModeIntent.OnTapEmptyArea) },
                onTransform = { dx, dy, zoomBy ->
                    if (screen.width == 0 || screen.height == 0) return@EmptyAreaGestures
                    val moved = ListeningModePlacement.moveCover(
                        cover = cover,
                        dx = dx / screen.width,
                        dy = dy / screen.height,
                        zoomBy = zoomBy,
                        screenAspect = screenAspect,
                        coverAspect = coverAspect,
                    )
                    sendIntent(ListeningModeIntent.OnChangeLayout(data.layout.copy(cover = moved)))
                },
                onTransformEnd = { sendIntent(ListeningModeIntent.OnFinishLayoutChange) },
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(shift.x, shift.y)
                    // 띠가 지나가는 동안 글씨도 함께 밀려 깨진 것처럼 보이게 한다.
                    .offset { IntOffset(((glitch?.shift ?: 0f) * screen.width * GLITCH_TEXT_SHIFT).roundToInt(), 0) },
            ) {
                // 사용자가 옮긴 조작부가 음반 자리와 겹치면 조작부가 누르기를 받아야 한다. 음반을 먼저 깐다.
                if (data.showsDisc) {
                    ListeningModeDiscView(
                        tracks = data.tracks,
                        currentIndex = data.currentTrackIndex,
                        isPlaying = data.isPlaying,
                        isInteractive = !data.isEditing,
                        glassRegistry = glassRegistry,
                        onSelectTrack = { sendIntent(ListeningModeIntent.OnSelectTrack(it)) },
                        onTap = { sendIntent(ListeningModeIntent.OnTapEmptyArea) },
                        onInteract = interact,
                    )
                }
                ListeningModePanelsView(
                    data = data,
                    position = position,
                    screen = screen,
                    glassRegistry = glassRegistry,
                    sendIntent = sendIntent,
                    onInteract = interact,
                    onClickText = { id ->
                        data.layout.texts.firstOrNull { it.id == id }?.let { textDialog = ListeningModeTextDialogTarget(it.id, it.content) }
                    },
                )
            }

            // 판 아래 흐림은 렌더러가 그려 함께 흐려지지 않는다. 판도 서서히 사라지게 하면 흐림만 남았다가
            // 끊기듯 사라지므로 바로 걷는다.
            if (data.isChromeVisible && !data.isEditing) {
                ListeningModeChromeView(
                    glassRegistry = glassRegistry,
                    onClickBack = navigateToBack,
                    onClickEdit = { sendIntent(ListeningModeIntent.OnClickEdit) },
                    modifier = Modifier.safeDrawingPadding(),
                )
            }
            if (data.isEditing) {
                ListeningModeEditChromeView(
                    glassRegistry = glassRegistry,
                    layout = data.layout,
                    onTogglePin = { sendIntent(ListeningModeIntent.OnTogglePin(it)) },
                    onSelectPlaybackBarStyle = { sendIntent(ListeningModeIntent.OnSelectPlaybackBarStyle(it)) },
                    onSelectEffects = { sendIntent(ListeningModeIntent.OnSelectEffects(it)) },
                    onClickAddText = { textDialog = ListeningModeTextDialogTarget(id = null, content = "") },
                    onClickDone = { sendIntent(ListeningModeIntent.OnClickEditDone) },
                    modifier = Modifier.safeDrawingPadding(),
                )
            }
        }
    }

    ListeningModeTextDialog(
        target = textDialog,
        onDismiss = { textDialog = null },
        onConfirm = { content ->
            val id = textDialog?.id
            sendIntent(if (id == null) ListeningModeIntent.OnAddText(content) else ListeningModeIntent.OnEditText(id, content))
        },
        onRemove = { textDialog?.id?.let { sendIntent(ListeningModeIntent.OnRemoveText(it)) } },
    )
}

/** 표지 위치는 손을 뗄 때 저장한다. */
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

/**
 * 조작부를 만지는 동안 사라지지 않게 알린다. 누르기를 가로채지는 않지만 붙은 자리가 터치를 받는 맨 위가
 * 되어 그 아래 형제는 터치를 못 받는다 — 화면 전체 크기의 상자에 붙이지 않는다.
 */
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
private fun ListeningModeScreenPreview() {
    JellyTubeTheme {
        Box(modifier = Modifier.height(390.dp)) {
            ListeningModeScreen(
                navigateToBack = {},
                data = ListeningModeUiState.getMock(),
                position = remember { mutableStateOf(72.seconds) },
                sendIntent = {},
            )
        }
    }
}
