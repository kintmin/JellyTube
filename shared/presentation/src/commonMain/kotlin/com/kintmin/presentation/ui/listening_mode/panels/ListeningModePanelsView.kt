package com.kintmin.presentation.ui.listening_mode.panels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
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
import com.kintmin.domain.listening_mode.model.ListeningModeLayout
import com.kintmin.domain.listening_mode.model.ListeningModePanel
import com.kintmin.domain.listening_mode.model.ListeningModePlaybackBarStyle
import com.kintmin.domain.listening_mode.rule.ListeningModePlacement
import com.kintmin.presentation.designsystem.theme.CardShape
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.PillShape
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
import com.kintmin.presentation.ui.listening_mode.texts.ListeningModeTextsView
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** 가사를 한 줄씩 늘리거나 줄이는 데 끄는 높이. 줄 높이와 같다. */
private val LYRICS_RESIZE_STEP = 32.dp
private val PLAYBACK_BAR_HEIGHT = 44.dp

/** 저장된 자리가 지금 화면 밖이면(비율이 다른 화면) 그리기 전에 안으로 끌어 맞춘다. */
@Composable
fun ListeningModePanelsView(
    data: ListeningModeUiState,
    position: State<Duration>,
    screen: IntSize,
    glassRegistry: GlassPlateRegistry,
    sendIntent: (ListeningModeIntent) -> Unit,
    onInteract: () -> Unit,
    onClickText: (id: Long) -> Unit,
) {
    val layout = data.layout
    var lyricsHeight by remember { mutableIntStateOf(0) }
    var barHeight by remember { mutableIntStateOf(0) }
    var clockHeight by remember { mutableIntStateOf(0) }
    var resizeStart by remember { mutableStateOf(layout) }
    val mover = rememberListeningModePanelMover(screen)
    val resizeStepPx = with(LocalDensity.current) { LYRICS_RESIZE_STEP.toPx() }
    fun change(layout: ListeningModeLayout) = sendIntent(ListeningModeIntent.OnChangeLayout(layout))
    val finish = {
        mover.end()
        sendIntent(ListeningModeIntent.OnFinishLayoutChange)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val showsLyrics = data.showsLyrics && (data.lyricLines.isNotEmpty() || data.isEditing)
        if (showsLyrics) {
            val lyrics = ListeningModePlacement.clampPanel(layout.lyrics, mover.heightFraction(lyricsHeight))
            ListeningModeEditablePanel(
                panel = lyrics,
                screen = screen,
                isEditing = data.isEditing,
                label = "가사 ${layout.lyricsLineCount}줄",
                onMove = { dx, dy -> change(layout.copy(lyrics = mover.move(lyrics, dx, dy, lyricsHeight))) },
                onResizeStart = { resizeStart = layout },
                onResize = { totalDx, totalDy ->
                    val start = resizeStart
                    change(layout.copy(
                        lyrics = mover.resize(start.lyrics, totalDx, lyricsHeight),
                        lyricsLineCount = ListeningModePlacement.snapLyricsLineCount(start.lyricsLineCount + totalDy / resizeStepPx),
                    ))
                },
                onGestureEnd = finish,
                onHeightChanged = { lyricsHeight = it },
                modifier = Modifier.observeInteraction(onInteract),
            ) {
                GlassPlate(registry = glassRegistry, key = "lyrics", shape = CardShape, modifier = Modifier.fillMaxWidth()) {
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
            val saved = if (isText) layout.playbackTime else layout.playbackBar
            fun place(panel: ListeningModePanel) =
                change(if (isText) layout.copy(playbackTime = panel) else layout.copy(playbackBar = panel))
            val bar = ListeningModePlacement.clampPanel(saved, mover.heightFraction(barHeight), barMin, barMax)
            ListeningModeEditablePanel(
                panel = bar,
                screen = screen,
                isEditing = data.isEditing,
                label = "재생바",
                onMove = { dx, dy -> place(mover.move(bar, dx, dy, barHeight, barMin, barMax)) },
                onResizeStart = { resizeStart = layout },
                onResize = { totalDx, _ ->
                    val start = if (isText) resizeStart.playbackTime else resizeStart.playbackBar
                    place(mover.resize(start, totalDx, barHeight, barMin, barMax))
                },
                onGestureEnd = finish,
                onHeightChanged = { barHeight = it },
                modifier = if (isText) Modifier else Modifier.observeInteraction(onInteract),
            ) {
                if (isText) {
                    ListeningModePlaybackTimeView(position = position.value)
                } else {
                    GlassPlate(
                        registry = glassRegistry,
                        key = "playback-bar",
                        shape = PillShape,
                        modifier = Modifier.fillMaxWidth().height(PLAYBACK_BAR_HEIGHT),
                    ) {
                        ListeningModePlaybackBarView(
                            isSeekEnabled = !data.isEditing,
                            position = position.value,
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
            val clock = ListeningModePlacement.clampPanel(layout.clock, mover.heightFraction(clockHeight), clockMin, clockMax)
            ListeningModeEditablePanel(
                panel = clock,
                screen = screen,
                isEditing = data.isEditing,
                label = "시계",
                onMove = { dx, dy -> change(layout.copy(clock = mover.move(clock, dx, dy, clockHeight, clockMin, clockMax))) },
                onResizeStart = { resizeStart = layout },
                onResize = { totalDx, _ ->
                    change(layout.copy(clock = mover.resize(resizeStart.clock, totalDx, clockHeight, clockMin, clockMax)))
                },
                onGestureEnd = finish,
                onHeightChanged = { clockHeight = it },
            ) {
                ListeningModeClockView()
            }
        }

        ListeningModeTextsView(
            layout = layout,
            screen = screen,
            isEditing = data.isEditing,
            mover = mover,
            onChangeLayout = ::change,
            onGestureEnd = finish,
            onClickText = onClickText,
        )

        mover.snap?.let { CenterGuides(isCenteredX = it.isCenteredX, isCenteredY = it.isCenteredY) }
    }
}

/** 가운데에 붙은 동안 그 축의 가운데 선을 보여 붙었다는 것을 알린다. */
@Composable
private fun CenterGuides(isCenteredX: Boolean, isCenteredY: Boolean) {
    val colors = JellyTubeTheme.colors
    Canvas(modifier = Modifier.fillMaxSize()) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))
        val stroke = 1.5.dp.toPx()
        if (isCenteredX) {
            drawLine(colors.overlayContentSecondary, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), stroke, pathEffect = dash)
        }
        if (isCenteredY) {
            drawLine(colors.overlayContentSecondary, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), stroke, pathEffect = dash)
        }
    }
}

@Preview
@Composable
private fun ListeningModePanelsViewPreview() {
    JellyTubeTheme {
        ListeningModePanelsView(
            data = ListeningModeUiState.getMock(),
            position = remember { mutableStateOf(72.seconds) },
            screen = IntSize(844, 390),
            glassRegistry = rememberGlassPlateRegistry(),
            sendIntent = {},
            onInteract = {},
            onClickText = {},
        )
    }
}
