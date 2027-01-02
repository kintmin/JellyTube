package com.kintmin.presentation.ui.ear_training.training_track.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.presentation.ui.ear_training.training.dayTextOf
import com.kintmin.presentation.ui.ear_training.training.text

private val PATH_WIDTH = 2.dp
private val MARK_SIZE = 24.dp

/** 과 하나. 왼쪽의 길이 위아래의 과와 이어진다. */
@Composable
internal fun TrackLessonRow(lesson: EarLesson, progress: LessonProgress?, isNext: Boolean, onClick: () -> Unit) {
    val pathColor = MaterialTheme.colorScheme.outlineVariant
    val stateText = when {
        progress != null -> progress.daysUntilReview?.let { "${dayTextOf(it)} 복습" } ?: "복습까지 마침"
        isNext -> "다음 과"
        else -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics { stateDescription = if (progress == null) "통과하지 않음" else "통과함" }
            .drawBehind {
                val x = (screenHorizontalMargin + MARK_SIZE / 2).toPx()
                drawLine(pathColor, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = PATH_WIDTH.toPx())
            }
            .heightIn(min = 60.dp)
            .padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PassedMark(isPassed = progress != null)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = lesson.text.title, style = MaterialTheme.typography.bodyLarge)
            if (stateText != null) {
                Text(
                    text = stateText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isNext) MaterialTheme.colorScheme.tertiary else JellyTubeTheme.colors.contentMuted,
                )
            }
        }
    }
}

@Composable
private fun PassedMark(isPassed: Boolean) {
    Surface(
        modifier = Modifier.size(MARK_SIZE),
        shape = CircleShape,
        color = if (isPassed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onTertiary,
        border = if (isPassed) null else BorderStroke(2.dp, JellyTubeTheme.colors.contentFaint),
    ) {
        if (isPassed) Icon(modifier = Modifier.padding(4.dp), imageVector = Icons.Rounded.Check, contentDescription = null)
    }
}

@Preview
@Composable
private fun TrackLessonRowPreview() {
    JellyTubeTheme {
        Column {
            TrackLessonRow(
                lesson = EarLesson.INTERVAL_THIRD,
                progress = LessonProgress(passedAtMillis = 0, reviewCount = 0, daysUntilReview = 1),
                isNext = false,
                onClick = {},
            )
            TrackLessonRow(lesson = EarLesson.INTERVAL_FIFTH, progress = null, isNext = true, onClick = {})
        }
    }
}

@Preview
@Composable
private fun PassedMarkPreview() {
    JellyTubeTheme { PassedMark(isPassed = true) }
}
