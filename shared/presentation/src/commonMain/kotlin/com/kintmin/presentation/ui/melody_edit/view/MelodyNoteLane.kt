package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.component.drawLayerNotes
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState

/** 음표 레이어 하나를 시간축에 줄여 그린다. 음소거한 레이어는 흐리다. */
@Composable
internal fun MelodyNoteLane(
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
        drawLayerNotes(layer, if (layer.isMuted) colors.contentFaint else colors.accentDeep, xOf = { viewport.xOf(score.msOf(it)) })
        drawPlayhead(viewport, positionMs.value, colors)
    }
}

@Preview
@Composable
private fun MelodyNoteLanePreview() {
    JellyTubeTheme {
        val data = MelodyEditUiState.getMock()
        MelodyNoteLane(
            modifier = Modifier.fillMaxWidth().height(LAYER_HEIGHT),
            layer = data.score.layers[0] as MelodyNoteLayer,
            score = data.score,
            viewport = rememberTimelineViewportState(initialVisibleMs = 8_000, maxVisibleRatio = 1f)
                .apply { updateContent(data.timelineMs); updateWidth(800f) },
            scrollState = rememberScrollState(),
            positionMs = remember { mutableLongStateOf(1_200) },
            onOpen = {},
        )
    }
}
