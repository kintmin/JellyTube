package com.kintmin.presentation.ui.ear_training.polyrhythm_test

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Polyrhythm

private val LANES_MAX_WIDTH = 400.dp
private val LANE_HEIGHT = 28.dp
private val LABEL_WIDTH = 36.dp
private val DOT_RADIUS = 7.dp
private val SOUNDING_DOT_RADIUS = 12.dp

/** 한 바퀴를 두 줄로 편 그림. 왼쪽에서 오른쪽으로 울리고, 세로로 나란한 점은 함께 울린다. */
@Composable
internal fun PolyrhythmLanesView(polyrhythm: Polyrhythm, upperOrder: Int?, lowerOrder: Int?, modifier: Modifier = Modifier) {
    Column(
        // 그림이 말하는 것은 채점한 까닭의 글에 모두 있다.
        modifier = modifier.widthIn(max = LANES_MAX_WIDTH).fillMaxWidth().clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Lane(label = "높음", count = polyrhythm.upper, soundingOrder = upperOrder)
        Lane(label = "낮음", count = polyrhythm.lower, soundingOrder = lowerOrder)
    }
}

@Composable
private fun Lane(label: String, count: Int, soundingOrder: Int?) {
    val lineColor = MaterialTheme.colorScheme.outline
    val dotColor = MaterialTheme.colorScheme.onSurface
    val emptyColor = MaterialTheme.colorScheme.background
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            modifier = Modifier.width(LABEL_WIDTH * LocalDensity.current.fontScale),
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
        Canvas(modifier = Modifier.weight(1f).height(LANE_HEIGHT)) {
            val margin = SOUNDING_DOT_RADIUS.toPx()
            val left = Offset(margin, size.height / 2)
            drawLine(lineColor, left, Offset(size.width, size.height / 2), strokeWidth = 1.dp.toPx())
            repeat(count) { order ->
                val center = left + Offset((size.width - margin) * order / count, 0f)
                if (order == soundingOrder) {
                    drawCircle(dotColor, SOUNDING_DOT_RADIUS.toPx(), center)
                } else {
                    drawCircle(emptyColor, DOT_RADIUS.toPx(), center)
                    drawCircle(dotColor, DOT_RADIUS.toPx(), center, style = Stroke(2.dp.toPx()))
                }
            }
        }
    }
}

@Preview
@Composable
private fun PolyrhythmLanesViewPreview() {
    JellyTubeTheme { PolyrhythmLanesView(Polyrhythm.FOUR_THREE, upperOrder = 1, lowerOrder = null) }
}
