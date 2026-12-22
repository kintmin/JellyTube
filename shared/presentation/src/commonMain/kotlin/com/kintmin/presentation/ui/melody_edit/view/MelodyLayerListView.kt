package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.component.core.JellyTubeDropdownMenu
import com.kintmin.presentation.component.drawLayerNotes
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState
import com.kintmin.presentation.ui.melody_edit.label

internal val LAYER_HEADER_WIDTH = 136.dp
internal val LAYER_HEIGHT = 72.dp

/** 레이어를 한 시간축에 쌓아 보인다. 누르면 그 레이어의 음표를 고치는 화면으로 들어간다. */
@Composable
internal fun MelodyLayerListView(
    data: MelodyEditUiState,
    viewport: TimelineViewportState,
    positionMs: State<Long>,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    Column(modifier = modifier.verticalScroll(scrollState)) {
        data.score.layers.forEachIndexed { index, layer ->
            if (layer !is MelodyNoteLayer) return@forEachIndexed
            Row(modifier = Modifier.height(LAYER_HEIGHT)) {
                LayerHeader(
                    layer = layer,
                    onOpen = { sendIntent(MelodyEditIntent.OnOpenLayer(index)) },
                    onDelete = { sendIntent(MelodyEditIntent.OnDeleteLayer(index)) },
                )
                LayerLane(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    layer = layer,
                    score = data.score,
                    viewport = viewport,
                    scrollState = scrollState,
                    positionMs = positionMs,
                    onOpen = { sendIntent(MelodyEditIntent.OnOpenLayer(index)) },
                )
            }
            HorizontalDivider(color = JellyTubeTheme.colors.outlineSubtle)
        }
        if (data.canAddLayer) {
            MelodyEmptyLayerRow(onSelect = { sendIntent(MelodyEditIntent.OnAddLayer(it)) })
        }
    }
}

@Composable
private fun LayerHeader(layer: MelodyNoteLayer, onOpen: () -> Unit, onDelete: () -> Unit) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .width(LAYER_HEADER_WIDTH)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClickLabel = "음표 고치기", onClick = onOpen)
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = layer.instrument.label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Box {
            IconButton(onClick = { isMenuExpanded = true }) {
                Icon(imageVector = Icons.Rounded.MoreVert, contentDescription = "${layer.instrument.label} 더보기")
            }
            JellyTubeDropdownMenu(expanded = isMenuExpanded, onDismissRequest = { isMenuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text("레이어 삭제") },
                    colors = MenuDefaults.itemColors(textColor = JellyTubeTheme.colors.destructiveContent),
                    onClick = {
                        isMenuExpanded = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun LayerLane(
    layer: MelodyNoteLayer,
    score: MelodyScore,
    viewport: TimelineViewportState,
    scrollState: ScrollState,
    positionMs: State<Long>,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    val currentOnOpen by rememberUpdatedState(onOpen)
    Canvas(
        modifier = modifier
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
        drawLayerNotes(layer, colors.accentDeep, xOf = { viewport.xOf(score.msOf(it)) })
        drawPlayhead(viewport, positionMs.value, colors)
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
            positionMs = remember { mutableLongStateOf(1_200) },
            sendIntent = {},
        )
    }
}
