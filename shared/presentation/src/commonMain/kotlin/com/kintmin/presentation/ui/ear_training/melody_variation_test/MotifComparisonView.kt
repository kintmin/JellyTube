package com.kintmin.presentation.ui.ear_training.melody_variation_test

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Motif

private val PICTURE_HEIGHT = 80.dp
private val PICTURE_MAX_WIDTH = 400.dp
private val BAR_HEIGHT = 10.dp
private val BAR_GAP = 2.dp

/** 두 멜로디를 겹친 그림. 오른쪽으로 갈수록 나중에, 위로 갈수록 높게 울린다. 바뀐 음만 색을 입힌다. */
@Composable
internal fun MotifComparisonView(original: Motif, compared: Motif, modifier: Modifier = Modifier) {
    val originalColor = MaterialTheme.colorScheme.onSurface
    val changedColor = MaterialTheme.colorScheme.tertiary
    val keptColor = MaterialTheme.colorScheme.outline
    Column(
        // 그림이 말하는 것은 채점한 까닭의 글에 모두 있다.
        modifier = modifier.widthIn(max = PICTURE_MAX_WIDTH).fillMaxWidth().clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(PICTURE_HEIGHT)) {
            val steps = original.steps + compared.steps
            val top = steps.max()
            val barHeight = BAR_HEIGHT.toPx()
            val stepHeight = (size.height - barHeight) / (top - steps.min())
            val unitWidth = size.width / maxOf(original.totalLength, compared.totalLength)
            val corner = CornerRadius(barHeight / 4)

            fun topLeftOf(motif: Motif, index: Int) =
                Offset(motif.starts[index] * unitWidth, (top - motif.steps[index]) * stepHeight)

            fun sizeOf(motif: Motif, index: Int) = Size(motif.lengths[index] * unitWidth - BAR_GAP.toPx(), barHeight)

            compared.steps.indices.forEach { index ->
                val topLeft = topLeftOf(compared, index)
                val barSize = sizeOf(compared, index)
                val isKept = topLeft == topLeftOf(original, index) && barSize == sizeOf(original, index)
                drawRoundRect(if (isKept) keptColor else changedColor, topLeft, barSize, corner)
            }
            val stroke = 1.5.dp.toPx()
            original.steps.indices.forEach { index ->
                val barSize = sizeOf(original, index)
                drawRoundRect(
                    color = originalColor,
                    topLeft = topLeftOf(original, index) + Offset(stroke / 2, stroke / 2),
                    size = Size(barSize.width - stroke, barSize.height - stroke),
                    cornerRadius = corner,
                    style = Stroke(stroke),
                )
            }
        }
        Text(
            text = "테두리는 처음 멜로디, 채운 막대는 이어진 멜로디",
            style = MaterialTheme.typography.labelMedium,
            color = JellyTubeTheme.colors.contentSubtle,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun MotifComparisonViewPreview() {
    JellyTubeTheme {
        MotifComparisonView(
            original = Motif(steps = listOf(0, 1, 2, 0), lengths = listOf(2, 2, 2, 2)),
            compared = Motif(steps = listOf(0, 1, 2, 4), lengths = listOf(2, 2, 2, 2)),
        )
    }
}
