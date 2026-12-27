package com.kintmin.presentation.ui.ear_training.training_run.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

private val DOT_SIZE = 10.dp
private val DOT_GAP = 5.dp
private val RING_WIDTH = 2.dp

/** 최근에 푼 [count] 문제. 맞힌 것은 채운 점, 틀린 것은 빈 고리, 아직 풀지 않은 것은 작은 점이다. [required] 는 맞혀야 하는 수다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecentResultsView(results: List<Boolean>, count: Int, required: Int?, modifier: Modifier = Modifier) {
    val recent = results.takeLast(count)
    val goalText = required?.let { "${count}개 중 ${it}개면 통과" }
    val spoken = "${count}문제 가운데 ${recent.size}문제를 풀어 ${recent.count { it }}문제를 맞혔습니다"
    val hitColor = MaterialTheme.colorScheme.tertiary
    val missColor = JellyTubeTheme.colors.destructiveContent
    val emptyColor = JellyTubeTheme.colors.contentMuted
    FlowRow(
        modifier = modifier.clearAndSetSemantics { contentDescription = listOfNotNull(spoken, goalText).joinToString() },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(modifier = Modifier.size(width = DOT_SIZE * count + DOT_GAP * (count - 1), height = DOT_SIZE)) {
            val radius = DOT_SIZE.toPx() / 2
            val ringWidth = RING_WIDTH.toPx()
            repeat(count) { index ->
                val center = Offset(radius + index * (DOT_SIZE + DOT_GAP).toPx(), radius)
                when (recent.getOrNull(index)) {
                    true -> drawCircle(color = hitColor, radius = radius, center = center)
                    false -> drawCircle(color = missColor, radius = radius - ringWidth / 2, center = center, style = Stroke(ringWidth))
                    null -> drawCircle(color = emptyColor, radius = radius / 3, center = center)
                }
            }
        }
        if (goalText != null) {
            Text(text = goalText, style = MaterialTheme.typography.labelMedium, color = JellyTubeTheme.colors.contentMuted)
        }
    }
}

@Preview
@Composable
private fun RecentResultsViewPreview() {
    JellyTubeTheme {
        RecentResultsView(results = listOf(true, false, true, true), count = 10, required = 8)
    }
}
