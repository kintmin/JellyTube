package com.kintmin.presentation.ui.ear_training.training.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.ear_training.training.LessonMark

private const val NEXT_DOT_RATIO = .4f

/** 과정표의 네모. */
@Composable
internal fun LessonMarkSquare(mark: LessonMark, modifier: Modifier = Modifier) =
    MarkShape(modifier = modifier.size(10.dp), mark = mark, shape = RectangleShape, lineWidth = 1.5.dp)

internal val LESSON_MARK_CIRCLE_SIZE = 24.dp

/** 과 목록의 동그라미. */
@Composable
internal fun LessonMarkCircle(mark: LessonMark, modifier: Modifier = Modifier) {
    MarkShape(modifier = modifier.size(LESSON_MARK_CIRCLE_SIZE), mark = mark, shape = CircleShape, lineWidth = 2.dp) {
        Icon(
            modifier = Modifier.size(16.dp),
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiary,
        )
    }
}

/** 색만으로 가리지 않게, 통과한 것은 채우고 다음 것은 가운데에 점을 찍는다. */
@Composable
private fun MarkShape(
    mark: LessonMark,
    shape: Shape,
    lineWidth: Dp,
    modifier: Modifier = Modifier,
    passedContent: @Composable () -> Unit = {},
) {
    val accent = MaterialTheme.colorScheme.tertiary
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (mark == LessonMark.PASSED) accent else MaterialTheme.colorScheme.background,
        border = when (mark) {
            LessonMark.PASSED -> null
            LessonMark.NEXT -> BorderStroke(lineWidth, accent)
            LessonMark.LEFT -> BorderStroke(lineWidth, JellyTubeTheme.colors.contentFaint)
        },
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (mark) {
                LessonMark.PASSED -> passedContent()
                LessonMark.NEXT -> Surface(modifier = Modifier.fillMaxSize(NEXT_DOT_RATIO), shape = shape, color = accent) {}
                LessonMark.LEFT -> Unit
            }
        }
    }
}

@Preview
@Composable
private fun LessonMarkSquarePreview() {
    JellyTubeTheme { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { LessonMark.entries.forEach { LessonMarkSquare(it) } } }
}

@Preview
@Composable
private fun LessonMarkCirclePreview() {
    JellyTubeTheme { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { LessonMark.entries.forEach { LessonMarkCircle(it) } } }
}

@Preview
@Composable
private fun MarkShapePreview() {
    JellyTubeTheme { MarkShape(modifier = Modifier.size(24.dp), mark = LessonMark.NEXT, shape = CircleShape, lineWidth = 2.dp) }
}
