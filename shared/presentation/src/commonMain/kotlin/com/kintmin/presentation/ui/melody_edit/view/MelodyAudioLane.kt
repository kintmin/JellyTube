package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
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
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.component.audio_timeline.SNAP_RADIUS
import com.kintmin.presentation.component.audio_timeline.TimelineGrab
import com.kintmin.presentation.component.audio_timeline.accentContainer
import com.kintmin.presentation.component.audio_timeline.drawClipBlocks
import com.kintmin.presentation.component.audio_timeline.drawClipGrips
import com.kintmin.presentation.component.audio_timeline.drawGrabHighlight
import com.kintmin.presentation.component.audio_timeline.drawMergeSeams
import com.kintmin.presentation.component.audio_timeline.drawWaveformBars
import com.kintmin.presentation.component.audio_timeline.timelineWaveformGestures
import com.kintmin.presentation.gesture.timeline.TimelineEdgeAutoScroller
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.rememberTimelineEdgeAutoScroller
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState

/** 음원 레이어 하나. 다른 레이어를 보면서 여기서 바로 자르고 옮긴다. 옮기는 조각은 [beatsMs] 에 달라붙는다. */
@Composable
internal fun MelodyAudioLane(
    layerIndex: Int,
    layer: MelodyAudioLayer,
    data: MelodyEditUiState,
    beatsMs: List<Long>,
    grab: TimelineGrab?,
    viewport: TimelineViewportState,
    autoScroller: TimelineEdgeAutoScroller,
    scrollState: ScrollState,
    positionMs: State<Long>,
    onGrabChanged: (TimelineGrab?) -> Unit,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    val moveHandlePainter = rememberVectorPainter(Icons.Rounded.DragIndicator)
    val isSelected = data.selectedAudioLayerIndex == layerIndex
    val selectedClipIndex = data.selectedClipIndex.takeIf { isSelected }
    val timeline = data.drawnTimelineOf(layer)
    val currentTimeline by rememberUpdatedState(timeline)
    val currentSelectedClipIndex by rememberUpdatedState(selectedClipIndex)
    val currentBeatsMs by rememberUpdatedState(beatsMs)
    val currentOnGrabChanged by rememberUpdatedState(onGrabChanged)
    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .pointerInput(layerIndex, viewport, autoScroller, scrollState, sendIntent) {
                    timelineWaveformGestures(
                        viewport = viewport,
                        autoScroller = autoScroller,
                        timeline = { currentTimeline },
                        selectedClipIndex = { currentSelectedClipIndex },
                        onTap = { ms ->
                            val index = currentTimeline.clipIndexAt(ms)
                            sendIntent(
                                if (index != null) MelodyEditIntent.OnSelectClip(layerIndex, index) else MelodyEditIntent.OnClearAudioSelection,
                            )
                        },
                        onGrabStarted = {
                            sendIntent(MelodyEditIntent.OnSelectClip(layerIndex, it.clipIndex))
                            currentOnGrabChanged(it)
                        },
                        onGrabEnded = {
                            currentOnGrabChanged(null)
                            sendIntent(MelodyEditIntent.OnGrabEnded)
                        },
                        onEdgeDragged = { index, edge, ms -> sendIntent(MelodyEditIntent.OnDragClipEdge(layerIndex, index, edge, ms)) },
                        onClipMoved = { index, ms ->
                            val snappedMs = viewport.snapMsAt(viewport.xOf(ms), currentBeatsMs, SNAP_RADIUS.toPx())
                            sendIntent(MelodyEditIntent.OnDragClip(layerIndex, index, snappedMs))
                        },
                        onPanY = { scrollState.dispatchRawDelta(-it) },
                    )
                },
        ) {
            drawGridLines(viewport, data.score, MelodyScore.TICKS_PER_BAR, colors)
            inset(horizontal = 0f, vertical = 4.dp.toPx()) {
                drawClipBlocks(colors, viewport, timeline, selectedClipIndex, if (layer.isMuted) colors.subtleFill else accentContainer)
                if (!layer.isMuted || isSelected) drawWaveformBars(colors, viewport, data.waveformOf(layer), timeline)
                drawMergeSeams(colors, viewport, timeline)
                drawClipGrips(colors, viewport, timeline, selectedClipIndex, grab, moveHandlePainter)
                drawGrabHighlight(colors, viewport, timeline, grab)
            }
            drawPlayhead(viewport, positionMs.value, colors)
        }
        data.problemOf(layer)?.let { problem ->
            Text(
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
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
private fun MelodyAudioLanePreview() {
    JellyTubeTheme {
        val data = MelodyEditUiState.getMock().copy(selectedAudioLayerIndex = 2, selectedClipIndex = 0)
        val viewport = rememberTimelineViewportState(initialVisibleMs = 8_000, maxVisibleRatio = 1f)
            .apply { updateContent(data.timelineMs); updateWidth(800f) }
        MelodyAudioLane(
            modifier = Modifier.fillMaxWidth().height(LAYER_HEIGHT),
            layerIndex = 2,
            layer = data.selectedAudioLayer!!,
            data = data,
            beatsMs = emptyList(),
            grab = null,
            viewport = viewport,
            autoScroller = rememberTimelineEdgeAutoScroller(viewport),
            scrollState = rememberScrollState(),
            positionMs = remember { mutableLongStateOf(1_200) },
            onGrabChanged = {},
            sendIntent = {},
        )
    }
}
