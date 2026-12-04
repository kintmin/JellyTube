package com.kintmin.presentation.ui.listening_mode.panels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kintmin.domain.app_setting.ListeningModePlacement
import com.kintmin.domain.app_setting.model.ListeningModeLayout
import com.kintmin.domain.app_setting.model.ListeningModePanel
import com.kintmin.domain.app_setting.model.ListeningModePlaybackBarStyle
import com.kintmin.domain.app_setting.model.ListeningModeSnap
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.overlayContentSecondary
import com.kintmin.presentation.ui.listening_mode.ListeningModeIntent
import com.kintmin.presentation.ui.listening_mode.ListeningModeUiState
import com.kintmin.presentation.ui.listening_mode.clock.ListeningModeClockView
import com.kintmin.presentation.ui.listening_mode.edit.ListeningModeEditablePanel
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlate
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlateRegistry
import com.kintmin.presentation.ui.listening_mode.glass.rememberGlassPlateRegistry
import com.kintmin.presentation.ui.listening_mode.lyrics.ListeningModeLyricsView
import com.kintmin.presentation.ui.listening_mode.observeInteraction
import com.kintmin.presentation.ui.listening_mode.playback_bar.ListeningModePlaybackBarView
import com.kintmin.presentation.ui.listening_mode.playback_bar.ListeningModePlaybackTimeView

/** 가사를 한 줄씩 늘리거나 줄이는 데 끄는 높이. 줄 높이와 같다. */
private val LYRICS_RESIZE_STEP = 32.dp
private val PLAYBACK_BAR_HEIGHT = 44.dp
/** 조작부의 가운데가 화면 가운데에서 이만큼 안이면 가운데에 붙는다. */
private val CENTER_SNAP = 12.dp

/** 저장된 자리가 지금 화면 밖이면(비율이 다른 화면) 그리기 전에 안으로 끌어 맞춘다. */
@Composable
fun ListeningModePanelsView(
    data: ListeningModeUiState,
    screen: IntSize,
    glassRegistry: GlassPlateRegistry,
    sendIntent: (ListeningModeIntent) -> Unit,
    onInteract: () -> Unit,
) {
    val layout = data.layout
    var lyricsHeight by remember { mutableIntStateOf(0) }
    var barHeight by remember { mutableIntStateOf(0) }
    var clockHeight by remember { mutableIntStateOf(0) }
    var resizeStart by remember { mutableStateOf(layout) }
    // 끄는 동안 손가락이 간 자리. 붙인 자리에서 다시 더하면 가운데에 붙은 채 빠져나오지 못한다.
    var dragRaw by remember { mutableStateOf<ListeningModePanel?>(null) }
    var snap by remember { mutableStateOf<ListeningModeSnap?>(null) }
    val density = LocalDensity.current
    val resizeStepPx = with(density) { LYRICS_RESIZE_STEP.toPx() }
    val snapPx = with(density) { CENTER_SNAP.toPx() }
    fun heightFraction(px: Int) = if (screen.height == 0) 0f else px / screen.height.toFloat()
    fun change(layout: ListeningModeLayout) = sendIntent(ListeningModeIntent.OnChangeLayout(layout))
    fun move(
        current: ListeningModePanel,
        dx: Float,
        dy: Float,
        heightPx: Int,
        minWidth: Float = ListeningModePlacement.MIN_PANEL_WIDTH,
        maxWidth: Float = 1f,
    ): ListeningModePanel {
        val start = dragRaw ?: current
        val raw = start.copy(x = start.x + dx / screen.width, y = start.y + dy / screen.height)
        dragRaw = raw
        val h = heightFraction(heightPx)
        val snapped = ListeningModePlacement.snapToCenter(
            ListeningModePlacement.clampPanel(raw, h, minWidth, maxWidth), h, snapPx / screen.width, snapPx / screen.height,
        )
        snap = snapped
        return ListeningModePlacement.clampPanel(snapped.panel, h, minWidth, maxWidth)
    }
    val finish = {
        dragRaw = null
        snap = null
        sendIntent(ListeningModeIntent.OnFinishLayoutChange)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val showsLyrics = data.showsLyrics && (data.lyricLines.isNotEmpty() || data.isEditing)
        if (showsLyrics) {
            val lyrics = ListeningModePlacement.clampPanel(layout.lyrics, heightFraction(lyricsHeight))
            ListeningModeEditablePanel(
                panel = lyrics,
                screen = screen,
                isEditing = data.isEditing,
                label = "가사 ${layout.lyricsLineCount}줄",
                onMove = { dx, dy -> change(layout.copy(lyrics = move(lyrics, dx, dy, lyricsHeight))) },
                onResizeStart = { resizeStart = layout },
                onResize = { totalDx, totalDy ->
                    val start = resizeStart
                    change(layout.copy(
                        lyrics = ListeningModePlacement.clampPanel(
                            start.lyrics.copy(width = start.lyrics.width + totalDx / screen.width),
                            heightFraction(lyricsHeight),
                        ),
                        lyricsLineCount = ListeningModePlacement.snapLyricsLineCount(start.lyricsLineCount + totalDy / resizeStepPx),
                    ))
                },
                onGestureEnd = finish,
                onHeightChanged = { lyricsHeight = it },
                modifier = Modifier.observeInteraction(onInteract),
            ) {
                GlassPlate(registry = glassRegistry, key = "lyrics", cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    ListeningModeLyricsView(
                        lines = data.lyricLines,
                        activeIndex = data.activeLyricIndex,
                        lineCount = layout.lyricsLineCount,
                    )
                }
            }
        }

        if (data.showsPlaybackBar) {
            val isText = layout.playbackBarStyle == ListeningModePlaybackBarStyle.TEXT
            val barMin = if (isText) ListeningModePlacement.TEXT_MIN_WIDTH else ListeningModePlacement.MIN_PANEL_WIDTH
            val barMax = if (isText) ListeningModePlacement.TEXT_MAX_WIDTH else 1f
            val bar = ListeningModePlacement.clampPanel(layout.playbackBar, heightFraction(barHeight), barMin, barMax)
            ListeningModeEditablePanel(
                panel = bar,
                screen = screen,
                isEditing = data.isEditing,
                label = "재생바",
                onMove = { dx, dy -> change(layout.copy(playbackBar = move(bar, dx, dy, barHeight, barMin, barMax))) },
                onResizeStart = { resizeStart = layout },
                onResize = { totalDx, _ ->
                    val start = resizeStart.playbackBar
                    change(layout.copy(playbackBar = ListeningModePlacement.clampPanel(
                        start.copy(width = start.width + totalDx / screen.width),
                        heightFraction(barHeight),
                        barMin,
                        barMax,
                    )))
                },
                onGestureEnd = finish,
                onHeightChanged = { barHeight = it },
                modifier = if (isText) Modifier else Modifier.observeInteraction(onInteract),
            ) {
                if (isText) {
                    ListeningModePlaybackTimeView(position = data.position)
                } else {
                    GlassPlate(
                        registry = glassRegistry,
                        key = "playback-bar",
                        cornerRadius = PLAYBACK_BAR_HEIGHT / 2,
                        modifier = Modifier.fillMaxWidth().height(PLAYBACK_BAR_HEIGHT),
                    ) {
                        ListeningModePlaybackBarView(
                            isSeekEnabled = !data.isEditing,
                            position = data.position,
                            duration = data.duration,
                            onChangeSeek = { sendIntent(ListeningModeIntent.OnChangeSeek(it)) },
                            onFinishSeek = { sendIntent(ListeningModeIntent.OnFinishSeek) },
                        )
                    }
                }
            }
        }

        if (data.showsClock) {
            val clockMin = ListeningModePlacement.TEXT_MIN_WIDTH
            val clockMax = ListeningModePlacement.TEXT_MAX_WIDTH
            val clock = ListeningModePlacement.clampPanel(layout.clock, heightFraction(clockHeight), clockMin, clockMax)
            ListeningModeEditablePanel(
                panel = clock,
                screen = screen,
                isEditing = data.isEditing,
                label = "시계",
                onMove = { dx, dy -> change(layout.copy(clock = move(clock, dx, dy, clockHeight, clockMin, clockMax))) },
                onResizeStart = { resizeStart = layout },
                onResize = { totalDx, _ ->
                    val start = resizeStart.clock
                    change(layout.copy(clock = ListeningModePlacement.clampPanel(
                        start.copy(width = start.width + totalDx / screen.width),
                        heightFraction(clockHeight),
                        clockMin,
                        clockMax,
                    )))
                },
                onGestureEnd = finish,
                onHeightChanged = { clockHeight = it },
            ) {
                ListeningModeClockView()
            }
        }

        snap?.let { CenterGuides(isCenteredX = it.isCenteredX, isCenteredY = it.isCenteredY) }
    }
}

/** 가운데에 붙은 동안 그 축의 가운데 선을 보여 붙었다는 것을 알린다. */
@Composable
private fun CenterGuides(isCenteredX: Boolean, isCenteredY: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))
        val stroke = 1.5.dp.toPx()
        if (isCenteredX) {
            drawLine(overlayContentSecondary, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), stroke, pathEffect = dash)
        }
        if (isCenteredY) {
            drawLine(overlayContentSecondary, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), stroke, pathEffect = dash)
        }
    }
}

@Preview
@Composable
private fun ListeningModePanelsViewPreview() {
    JellyTubeTheme {
        ListeningModePanelsView(
            data = ListeningModeUiState.getMock(),
            screen = IntSize(844, 390),
            glassRegistry = rememberGlassPlateRegistry(),
            sendIntent = {},
            onInteract = {},
        )
    }
}
