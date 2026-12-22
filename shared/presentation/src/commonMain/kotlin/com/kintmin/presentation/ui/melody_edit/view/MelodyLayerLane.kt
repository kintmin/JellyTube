package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyLayer
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.component.audio_timeline.accentContainer
import com.kintmin.presentation.component.audio_timeline.drawWaveformBars
import com.kintmin.presentation.component.drawLayerClips
import com.kintmin.presentation.component.drawLayerNotes
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState

/** 레이어 하나를 시간축에 줄여 그린다. 음소거한 레이어는 흐리다. */
@Composable
internal fun MelodyLayerLane(
    layer: MelodyLayer,
    data: MelodyEditUiState,
    viewport: TimelineViewportState,
    scrollState: ScrollState,
    positionMs: State<Long>,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    val score = data.score
    val currentOnOpen by rememberUpdatedState(onOpen)
    val drawnTimeline = (layer as? MelodyAudioLayer)?.let(data::drawnTimelineOf)
    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .pointerInput(viewport, scrollState) {
                    tapOrPan(
                        viewport = viewport,
                        onPanY = { scrollState.dispatchRawDelta(-it) },
                        onTap = { currentOnOpen() },
                    )
                },
        ) {
            drawGridLines(viewport, score, MelodyScore.TICKS_PER_BAR, colors)
            when (layer) {
                is MelodyNoteLayer ->
                    drawLayerNotes(layer, if (layer.isMuted) colors.contentFaint else colors.accentDeep, xOf = { viewport.xOf(score.msOf(it)) })

                is MelodyAudioLayer -> {
                    drawLayerClips(layer, if (layer.isMuted) colors.subtleFill else accentContainer, xOf = viewport::xOf)
                    if (!layer.isMuted) {
                        clipRect(right = viewport.xOf(layer.timeline.endMs).coerceIn(0f, size.width)) {
                            drawWaveformBars(colors, viewport, data.waveformOf(layer), drawnTimeline!!)
                        }
                    }
                }
            }
            drawPlayhead(viewport, positionMs.value, colors)
        }
        (layer as? MelodyAudioLayer)?.let(data::problemOf)?.let { problem ->
            Text(
                modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 8.dp, vertical = 4.dp),
                text = problem.message,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun MelodyLayerLanePreview() {
    JellyTubeTheme {
        val data = MelodyEditUiState.getMock()
        MelodyLayerLane(
            modifier = Modifier.height(LAYER_HEIGHT),
            layer = data.score.layers[2],
            data = data,
            viewport = rememberTimelineViewportState(initialVisibleMs = 8_000, maxVisibleRatio = 1f)
                .apply { updateContent(data.timelineMs); updateWidth(800f) },
            scrollState = rememberScrollState(),
            positionMs = remember { mutableLongStateOf(1_200) },
            onOpen = {},
        )
    }
}
