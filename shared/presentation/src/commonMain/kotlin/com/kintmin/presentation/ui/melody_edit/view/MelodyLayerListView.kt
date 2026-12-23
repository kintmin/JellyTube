package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.presentation.component.audio_timeline.TimelineGrab
import com.kintmin.presentation.gesture.timeline.TimelineEdgeAutoScroller
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.pinchAcrossRows
import com.kintmin.presentation.gesture.timeline.rememberTimelineEdgeAutoScroller
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState

internal val LAYER_HEADER_WIDTH = 136.dp
internal val LAYER_HEIGHT = 96.dp

/** 레이어를 한 시간축에 쌓아 보인다. 음표 레이어는 누르면 음표를 찍는 화면을 열고, 음원 레이어는 여기서 바로 고친다. */
@Composable
internal fun MelodyLayerListView(
    data: MelodyEditUiState,
    beatsMs: List<Long>,
    viewport: TimelineViewportState,
    autoScroller: TimelineEdgeAutoScroller,
    scrollState: ScrollState,
    positionMs: State<Long>,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var grab by remember { mutableStateOf<TimelineGrab?>(null) }
    Box(
        modifier = modifier.pointerInput(viewport, scrollState, sendIntent) {
            pinchAcrossRows(
                viewport = viewport,
                contentLeftPx = LAYER_HEADER_WIDTH.toPx(),
                onPinchStarted = { if (grab != null) sendIntent(MelodyEditIntent.OnCancelClipGrab) },
                onPanY = { scrollState.dispatchRawDelta(-it) },
            )
        },
    ) {
        // 레이어 아래의 빈 곳. 레이어를 누른 것은 여기까지 오지 않는다
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(sendIntent) { detectTapGestures { sendIntent(MelodyEditIntent.OnClearAudioSelection) } },
        )
        Column(modifier = Modifier.verticalScroll(scrollState)) {
            data.score.layers.forEachIndexed { index, layer ->
                val isSelected = index == data.selectedAudioLayerIndex
                Row(modifier = Modifier.height(LAYER_HEIGHT)) {
                    MelodyLayerHeader(
                        index = index,
                        layer = layer,
                        title = data.titleOf(layer),
                        isSelected = isSelected,
                        sendIntent = sendIntent,
                    )
                    val laneModifier = Modifier.weight(1f).fillMaxHeight()
                    when (layer) {
                        is MelodyNoteLayer -> MelodyNoteLane(
                            modifier = laneModifier,
                            layer = layer,
                            score = data.score,
                            viewport = viewport,
                            scrollState = scrollState,
                            positionMs = positionMs,
                            onOpen = { sendIntent(MelodyEditIntent.OnOpenLayer(index)) },
                        )

                        is MelodyAudioLayer -> MelodyAudioLane(
                            modifier = laneModifier,
                            layerIndex = index,
                            layer = layer,
                            data = data,
                            beatsMs = beatsMs,
                            grab = grab.takeIf { isSelected },
                            viewport = viewport,
                            autoScroller = autoScroller,
                            scrollState = scrollState,
                            positionMs = positionMs,
                            onGrabChanged = { grab = it },
                            sendIntent = sendIntent,
                        )
                    }
                }
                HorizontalDivider(color = JellyTubeTheme.colors.outlineSubtle)
            }
            if (data.canAddLayer) MelodyEmptyLayerRow(isAddingAudio = data.isAddingAudio, sendIntent = sendIntent)
        }
    }
}

@Preview
@Composable
private fun MelodyLayerListViewPreview() {
    JellyTubeTheme {
        val data = MelodyEditUiState.getMock().copy(selectedAudioLayerIndex = 2, selectedClipIndex = 0)
        val viewport = rememberTimelineViewportState(initialVisibleMs = 8_000, maxVisibleRatio = 1f)
            .apply { updateContent(data.timelineMs); updateWidth(800f) }
        MelodyLayerListView(
            data = data,
            beatsMs = emptyList(),
            viewport = viewport,
            autoScroller = rememberTimelineEdgeAutoScroller(viewport),
            scrollState = rememberScrollState(),
            positionMs = remember { mutableLongStateOf(1_200) },
            sendIntent = {},
        )
    }
}
