package com.kintmin.presentation.ui.fullscreen.panels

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
import com.kintmin.domain.app_setting.FullscreenPlacement
import com.kintmin.domain.app_setting.model.FullscreenLayout
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.fullscreen.FullscreenIntent
import com.kintmin.presentation.ui.fullscreen.FullscreenUiState
import com.kintmin.presentation.ui.fullscreen.edit.FullscreenEditablePanel
import com.kintmin.presentation.ui.fullscreen.glass.GlassPlate
import com.kintmin.presentation.ui.fullscreen.glass.GlassPlateRegistry
import com.kintmin.presentation.ui.fullscreen.glass.rememberGlassPlateRegistry
import com.kintmin.presentation.ui.fullscreen.lyrics.FullscreenLyricsView
import com.kintmin.presentation.ui.fullscreen.observeInteraction
import com.kintmin.presentation.ui.fullscreen.playback_bar.FullscreenPlaybackBarView

/** 가사를 한 줄씩 늘리거나 줄이는 데 끄는 높이. 줄 높이와 같다. */
private val LYRICS_RESIZE_STEP = 32.dp
private val PLAYBACK_BAR_HEIGHT = 52.dp

/**
 * 가사와 재생바를 배치대로 놓는다. 저장된 자리가 지금 화면 밖이면(비율이 다른 화면) 그리기 전에 안으로
 * 끌어 맞춘다. 편집 중에는 끌어 옮기고 손잡이로 크기를 바꾼다.
 */
@Composable
fun FullscreenPanelsView(
    data: FullscreenUiState,
    screen: IntSize,
    glassRegistry: GlassPlateRegistry,
    sendIntent: (FullscreenIntent) -> Unit,
    onInteract: () -> Unit,
) {
    val layout = data.layout
    var lyricsHeight by remember { mutableIntStateOf(0) }
    var barHeight by remember { mutableIntStateOf(0) }
    var resizeStart by remember { mutableStateOf(layout) }
    val resizeStepPx = with(LocalDensity.current) { LYRICS_RESIZE_STEP.toPx() }
    fun heightFraction(px: Int) = if (screen.height == 0) 0f else px / screen.height.toFloat()
    fun change(layout: FullscreenLayout) = sendIntent(FullscreenIntent.OnChangeLayout(layout))
    val finish = { sendIntent(FullscreenIntent.OnFinishLayoutChange) }

    Box(modifier = Modifier.fillMaxSize()) {
        val showsLyrics = data.showsLyrics && (data.lyricLines.isNotEmpty() || data.isEditing)
        AnimatedVisibility(visible = showsLyrics, enter = fadeIn(), exit = fadeOut()) {
            val lyrics = FullscreenPlacement.clampPanel(layout.lyrics, heightFraction(lyricsHeight))
            FullscreenEditablePanel(
                panel = lyrics,
                screen = screen,
                isEditing = data.isEditing,
                label = "가사 ${layout.lyricsLineCount}줄",
                onMove = { dx, dy ->
                    change(layout.copy(lyrics = FullscreenPlacement.clampPanel(
                        lyrics.copy(x = lyrics.x + dx / screen.width, y = lyrics.y + dy / screen.height),
                        heightFraction(lyricsHeight),
                    )))
                },
                onResizeStart = { resizeStart = layout },
                onResize = { totalDx, totalDy ->
                    val start = resizeStart
                    change(layout.copy(
                        lyrics = FullscreenPlacement.clampPanel(
                            start.lyrics.copy(width = start.lyrics.width + totalDx / screen.width),
                            heightFraction(lyricsHeight),
                        ),
                        lyricsLineCount = FullscreenPlacement.snapLyricsLineCount(start.lyricsLineCount + totalDy / resizeStepPx),
                    ))
                },
                onGestureEnd = finish,
                onHeightChanged = { lyricsHeight = it },
                modifier = Modifier.observeInteraction(onInteract),
            ) {
                GlassPlate(registry = glassRegistry, key = "lyrics", cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                    FullscreenLyricsView(
                        lines = data.lyricLines,
                        activeIndex = data.activeLyricIndex,
                        lineCount = layout.lyricsLineCount,
                    )
                }
            }
        }

        AnimatedVisibility(visible = data.showsPlaybackBar, enter = fadeIn(), exit = fadeOut()) {
            val bar = FullscreenPlacement.clampPanel(layout.playbackBar, heightFraction(barHeight))
            FullscreenEditablePanel(
                panel = bar,
                screen = screen,
                isEditing = data.isEditing,
                label = "재생바",
                onMove = { dx, dy ->
                    change(layout.copy(playbackBar = FullscreenPlacement.clampPanel(
                        bar.copy(x = bar.x + dx / screen.width, y = bar.y + dy / screen.height),
                        heightFraction(barHeight),
                    )))
                },
                onResizeStart = { resizeStart = layout },
                onResize = { totalDx, _ ->
                    val start = resizeStart.playbackBar
                    change(layout.copy(playbackBar = FullscreenPlacement.clampPanel(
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
                    FullscreenPlaybackBarView(
                        isPlaying = data.isPlaying,
                        position = data.position,
                        duration = data.duration,
                        onClickPlayOrPause = { sendIntent(FullscreenIntent.OnClickPlayOrPause) },
                        onChangeSeek = { sendIntent(FullscreenIntent.OnChangeSeek(it)) },
                        onFinishSeek = { sendIntent(FullscreenIntent.OnFinishSeek) },
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun FullscreenPanelsViewPreview() {
    JellyTubeTheme {
        FullscreenPanelsView(
            data = FullscreenUiState.getMock(),
            screen = IntSize(844, 390),
            glassRegistry = rememberGlassPlateRegistry(),
            sendIntent = {},
            onInteract = {},
        )
    }
}
