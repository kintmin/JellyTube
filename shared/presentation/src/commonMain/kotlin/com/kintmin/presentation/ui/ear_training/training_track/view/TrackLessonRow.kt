package com.kintmin.presentation.ui.ear_training.training_track.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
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
import com.kintmin.presentation.ui.ear_training.training.LessonMark
import com.kintmin.presentation.ui.ear_training.training.dayTextOf
import com.kintmin.presentation.ui.ear_training.training.text
import com.kintmin.presentation.ui.ear_training.training.view.LESSON_MARK_CIRCLE_SIZE
import com.kintmin.presentation.ui.ear_training.training.view.LessonMarkCircle

private val PATH_WIDTH = 2.dp

/** 과 하나. 왼쪽의 길이 위아래의 과와 이어진다. */
@Composable
internal fun TrackLessonRow(lesson: EarLesson, mark: LessonMark, progress: LessonProgress?, onClick: () -> Unit) {
    val pathColor = MaterialTheme.colorScheme.outlineVariant
    val stateText = when {
        progress != null -> progress.daysUntilReview?.let { "${dayTextOf(it)} 복습" } ?: "복습까지 마침"
        mark == LessonMark.NEXT -> "다음 과"
        else -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics { stateDescription = if (progress == null) "통과하지 않음" else "통과함" }
            .drawBehind {
                val x = (screenHorizontalMargin + LESSON_MARK_CIRCLE_SIZE / 2).toPx()
                drawLine(pathColor, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = PATH_WIDTH.toPx())
            }
            .heightIn(min = 60.dp)
            .padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LessonMarkCircle(mark)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = lesson.text.title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = listOfNotNull(stateText, lesson.text.shortSource).joinToString(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (mark == LessonMark.NEXT) MaterialTheme.colorScheme.tertiary else JellyTubeTheme.colors.contentMuted,
            )
        }
    }
}

@Preview
@Composable
private fun TrackLessonRowPreview() {
    JellyTubeTheme {
        Column {
            TrackLessonRow(
                lesson = EarLesson.INTERVAL_THIRD,
                mark = LessonMark.PASSED,
                progress = LessonProgress(passedAtMillis = 0, reviewCount = 0, daysUntilReview = 1),
                onClick = {},
            )
            TrackLessonRow(lesson = EarLesson.INTERVAL_FIFTH, mark = LessonMark.NEXT, progress = null, onClick = {})
        }
    }
}
