package com.kintmin.presentation.ui.listening_mode.panels

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kintmin.domain.app_setting.ListeningModePlacement
import com.kintmin.domain.app_setting.model.ListeningModeLayout
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.listening_mode.ListeningModeIntent
import com.kintmin.presentation.ui.listening_mode.ListeningModeUiState
import com.kintmin.presentation.ui.listening_mode.edit.ListeningModeEditablePanel
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlate
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlateRegistry
import com.kintmin.presentation.ui.listening_mode.glass.rememberGlassPlateRegistry
import com.kintmin.presentation.ui.listening_mode.lyrics.ListeningModeLyricsView
import com.kintmin.presentation.ui.listening_mode.observeInteraction
import com.kintmin.presentation.ui.listening_mode.playback_bar.ListeningModePlaybackBarView

/** 가사를 한 줄씩 늘리거나 줄이는 데 끄는 높이. 줄 높이와 같다. */
private val LYRICS_RESIZE_STEP = 32.dp
private val PLAYBACK_BAR_HEIGHT = 44.dp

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
    var resizeStart by remember { mutableStateOf(layout) }
    val resizeStepPx = with(LocalDensity.current) { LYRICS_RESIZE_STEP.toPx() }
    fun heightFraction(px: Int) = if (screen.height == 0) 0f else px / screen.height.toFloat()
    fun change(layout: ListeningModeLayout) = sendIntent(ListeningModeIntent.OnChangeLayout(layout))
    val finish = { sendIntent(ListeningModeIntent.OnFinishLayoutChange) }

    Box(modifier = Modifier.fillMaxSize()) {
        val showsLyrics = data.showsLyrics && (data.lyricLines.isNotEmpty() || data.isEditing)
        AnimatedVisibility(visible = showsLyrics, enter = fadeIn(), exit = fadeOut()) {
            val lyrics = ListeningModePlacement.clampPanel(layout.lyrics, heightFraction(lyricsHeight))
            ListeningModeEditablePanel(
                panel = lyrics,
                screen = screen,
                isEditing = data.isEditing,
                label = "가사 ${layout.lyricsLineCount}줄",
                onMove = { dx, dy ->
                    change(layout.copy(lyrics = ListeningModePlacement.clampPanel(
                        lyrics.copy(x = lyrics.x + dx / screen.width, y = lyrics.y + dy / screen.height),
                        heightFraction(lyricsHeight),
                    )))
                },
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

        AnimatedVisibility(visible = data.showsPlaybackBar, enter = fadeIn(), exit = fadeOut()) {
            val bar = ListeningModePlacement.clampPanel(layout.playbackBar, heightFraction(barHeight))
            ListeningModeEditablePanel(
                panel = bar,
                screen = screen,
                isEditing = data.isEditing,
                label = "재생바",
                onMove = { dx, dy ->
                    change(layout.copy(playbackBar = ListeningModePlacement.clampPanel(
                        bar.copy(x = bar.x + dx / screen.width, y = bar.y + dy / screen.height),
                        heightFraction(barHeight),
                    )))
                },
                onResizeStart = { resizeStart = layout },
                onResize = { totalDx, _ ->
                    val start = resizeStart.playbackBar
                    change(layout.copy(playbackBar = ListeningModePlacement.clampPanel(
                        start.copy(width = start.width + totalDx / screen.width),
                        heightFraction(barHeight),
                    )))
                },
                onGestureEnd = finish,
                onHeightChanged = { barHeight = it },
                modifier = Modifier.observeInteraction(onInteract),
            ) {
                GlassPlate(
                    registry = glassRegistry,
                    key = "playback-bar",
                    cornerRadius = PLAYBACK_BAR_HEIGHT / 2,
                    modifier = Modifier.fillMaxWidth().height(PLAYBACK_BAR_HEIGHT),
                ) {
                    ListeningModePlaybackBarView(
                        position = data.position,
                        duration = data.duration,
                        onChangeSeek = { sendIntent(ListeningModeIntent.OnChangeSeek(it)) },
                        onFinishSeek = { sendIntent(ListeningModeIntent.OnFinishSeek) },
                    )
                }
            }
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
