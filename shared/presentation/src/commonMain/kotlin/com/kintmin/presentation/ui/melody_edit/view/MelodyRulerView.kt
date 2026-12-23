package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.ChartLabelStyle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.component.audio_timeline.SNAP_RADIUS
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState

private val MIN_LABEL_GAP = 32.dp

/** 마디 번호를 적은 눈금. 누르거나 끌면 듣는 자리를 옮긴다. [snapTargetsMs] 가까이에서는 거기에 달라붙는다. */
@Composable
internal fun MelodyRulerView(
    viewport: TimelineViewportState,
    score: MelodyScore,
    positionMs: State<Long>,
    snapTargetsMs: List<Long>,
    onSeek: (Long) -> Unit,
    onSeekEnded: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = ChartLabelStyle.copy(color = colors.contentMuted)
    val currentSnapTargetsMs by rememberUpdatedState(snapTargetsMs)
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnSeekEnded by rememberUpdatedState(onSeekEnded)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clipToBounds()
            // 레이어가 하나도 없을 때도 눈금은 있으므로 폭은 여기서 잰다
            .onSizeChanged { viewport.updateWidth(it.width.toFloat()) }
            .semantics { contentDescription = "마디 눈금. 누르면 듣는 자리를 옮깁니다" }
            .pointerInput(viewport) {
                awaitEachGesture {
                    var change = awaitFirstDown()
                    try {
                        while (change.pressed) {
                            currentOnSeek(viewport.snapMsAt(change.position.x, currentSnapTargetsMs, SNAP_RADIUS.toPx()))
                            change.consume()
                            change = awaitPointerEvent().changes.firstOrNull { it.id == change.id } ?: break
                        }
                    } finally {
                        currentOnSeekEnded()
                    }
                }
            },
    ) {
        val barPx = score.msOf(MelodyScore.TICKS_PER_BAR) / viewport.msPerPx
        var barStep = 1
        while (barPx * barStep < MIN_LABEL_GAP.toPx()) barStep *= 2
        var bar = score.tickAt(viewport.visibleStartMs.toLong()) / MelodyScore.TICKS_PER_BAR / barStep * barStep
        while (true) {
            val x = viewport.xOf(score.msOf(bar * MelodyScore.TICKS_PER_BAR))
            if (x > size.width) break
            drawLine(colors.contentFaint, Offset(x, size.height * 0.6f), Offset(x, size.height), 1.dp.toPx())
            drawText(textMeasurer, "${bar + 1}", Offset(x + 4.dp.toPx(), 8.dp.toPx()), labelStyle)
            bar += barStep
        }
        drawPlayhead(viewport, positionMs.value, colors)
    }
}

@Preview
@Composable
private fun MelodyRulerViewPreview() {
    JellyTubeTheme {
        MelodyRulerView(
            viewport = rememberTimelineViewportState(initialVisibleMs = 8_000, maxVisibleRatio = 1f)
                .apply { updateContent(16_000) },
            score = MelodyEditUiState.getMock().score,
            positionMs = remember { mutableLongStateOf(1_200) },
            snapTargetsMs = emptyList(),
            onSeek = {},
            onSeekEnded = {},
        )
    }
}
