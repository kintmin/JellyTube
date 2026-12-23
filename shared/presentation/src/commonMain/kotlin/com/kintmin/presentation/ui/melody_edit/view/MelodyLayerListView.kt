package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState

internal val LAYER_HEADER_WIDTH = 136.dp
internal val LAYER_HEIGHT = 96.dp

/** 레이어를 한 시간축에 쌓아 보인다. 누르면 그 레이어의 음표나 음원을 고치는 화면으로 들어간다. */
@Composable
internal fun MelodyLayerListView(
    data: MelodyEditUiState,
    viewport: TimelineViewportState,
    scrollState: ScrollState,
    positionMs: State<Long>,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.verticalScroll(scrollState)) {
        data.score.layers.forEachIndexed { index, layer ->
            Row(modifier = Modifier.height(LAYER_HEIGHT)) {
                MelodyLayerHeader(index = index, layer = layer, title = data.titleOf(layer), sendIntent = sendIntent)
                MelodyLayerLane(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    layer = layer,
                    data = data,
                    viewport = viewport,
                    scrollState = scrollState,
                    positionMs = positionMs,
                    onOpen = { sendIntent(MelodyEditIntent.OnOpenLayer(index)) },
                )
            }
            HorizontalDivider(color = JellyTubeTheme.colors.outlineSubtle)
        }
        if (data.canAddLayer) MelodyEmptyLayerRow(isAddingAudio = data.isAddingAudio, sendIntent = sendIntent)
    }
}

@Preview
@Composable
private fun MelodyLayerListViewPreview() {
    JellyTubeTheme {
        val data = MelodyEditUiState.getMock()
        MelodyLayerListView(
            data = data,
            viewport = rememberTimelineViewportState(initialVisibleMs = 8_000, maxVisibleRatio = 1f)
                .apply { updateContent(data.timelineMs); updateWidth(800f) },
            scrollState = rememberScrollState(),
            positionMs = remember { mutableLongStateOf(1_200) },
            sendIntent = {},
        )
    }
}
