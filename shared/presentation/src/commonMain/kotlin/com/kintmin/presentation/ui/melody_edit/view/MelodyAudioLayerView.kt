package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.component.audio_timeline.SNAP_RADIUS
import com.kintmin.presentation.component.audio_timeline.TimelineGrab
import com.kintmin.presentation.component.audio_timeline.TimelineRulerView
import com.kintmin.presentation.component.audio_timeline.TimelineWaveformView
import com.kintmin.presentation.component.audio_timeline.baselineSnapTargetsMs
import com.kintmin.presentation.component.audio_timeline.endSnapTargetsMs
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState

private val MAX_WAVEFORM_HEIGHT = 280.dp

/** 음원 레이어 하나를 자르고 옮긴다. 음원 편집과 같은 파형을 쓰고, 기준선이 곧 듣는 자리다. 마디 선을 겹쳐 박에 맞출 수 있다. */
@Composable
internal fun MelodyAudioLayerView(
    data: MelodyEditUiState,
    layer: MelodyAudioLayer,
    viewport: TimelineViewportState,
    positionMs: State<Long>,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    val snapRadiusPx = with(LocalDensity.current) { SNAP_RADIUS.toPx() }
    val beatsMs = remember(data.score.bpm, data.timelineMs) {
        (0..data.score.tickAt(data.timelineMs) step MelodyNote.TICKS_PER_BEAT).map(data.score::msOf)
    }
    var grab by remember { mutableStateOf<TimelineGrab?>(null) }
    Column(modifier = modifier) {
        TimelineRulerView(
            modifier = Modifier,
            viewport = viewport,
            baselineMs = positionMs.value,
            endMs = layer.timeline.endMs,
            canSplit = data.canSplit,
            canMerge = data.canMerge,
            baselineSnapTargetsMs = remember(layer.timeline, beatsMs) { layer.timeline.baselineSnapTargetsMs() + beatsMs },
            endSnapTargetsMs = remember(layer.timeline) { layer.timeline.endSnapTargetsMs() },
            onBaselineChanged = { sendIntent(MelodyEditIntent.OnSeek(it)) },
            onEndChanged = { sendIntent(MelodyEditIntent.OnDragTimelineEnd(it)) },
            onDragEnded = {
                sendIntent(MelodyEditIntent.OnSeekEnded)
                sendIntent(MelodyEditIntent.OnGrabEnded)
            },
        )
        Box(modifier = Modifier.weight(1f, fill = false).heightIn(max = MAX_WAVEFORM_HEIGHT).fillMaxHeight()) {
            TimelineWaveformView(
                modifier = Modifier.fillMaxSize(),
                viewport = viewport,
                waveform = data.waveformOf(layer),
                timeline = data.drawnTimelineOf(layer),
                selectedClipIndex = data.selectedClipIndex,
                grab = grab,
                baselineMs = positionMs.value,
                previewPositionMs = null,
                onClipSelected = { sendIntent(MelodyEditIntent.OnSelectClip(it)) },
                onClipEdgeDragged = { index, edge, ms -> sendIntent(MelodyEditIntent.OnDragClipEdge(index, edge, ms)) },
                onClipMoved = { index, ms ->
                    sendIntent(MelodyEditIntent.OnDragClip(index, viewport.snapMsAt(viewport.xOf(ms), beatsMs, snapRadiusPx)))
                },
                onGrabChanged = {
                    grab = it
                    if (it == null) sendIntent(MelodyEditIntent.OnGrabEnded)
                },
            )
            Canvas(modifier = Modifier.matchParentSize().clipToBounds()) {
                drawGridLines(viewport, data.score, MelodyScore.TICKS_PER_BAR, colors)
            }
        }
        MelodyAudioStatusRow(
            problem = data.problemOf(layer),
            layerIndex = data.openedLayerIndex,
            isAddingAudio = data.isAddingAudio,
            sendIntent = sendIntent,
        )
    }
}

@Preview
@Composable
private fun MelodyAudioLayerViewPreview() {
    JellyTubeTheme {
        val data = MelodyEditUiState.getMock().copy(openedLayerIndex = 2, selectedClipIndex = 0)
        MelodyAudioLayerView(
            data = data,
            layer = data.openedAudioLayer!!,
            viewport = rememberTimelineViewportState(initialVisibleMs = 4_000, maxVisibleRatio = 1f)
                .apply { updateContent(data.timelineMs) },
            positionMs = remember { mutableLongStateOf(1_200) },
            sendIntent = {},
        )
    }
}
