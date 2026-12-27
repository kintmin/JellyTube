package com.kintmin.presentation.ui.ear_training.lesson.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.LESSON_REVIEW_COUNT
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.rule.goal
import com.kintmin.domain.ear_training.rule.introductoryPairs
import com.kintmin.presentation.component.core.MetaField
import com.kintmin.presentation.ui.ear_training.training.dayTextOf
import com.kintmin.presentation.ui.ear_training.training.passText
import com.kintmin.presentation.ui.ear_training.training.text

/** 무엇을 묻고 어떻게 통과하는지, 배우는 차례를 어디서 본떴는지. */
@Composable
internal fun LessonInfoView(lesson: EarLesson, progress: LessonProgress?, modifier: Modifier = Modifier) {
    val text = lesson.text
    val fields = listOfNotNull(
        "묻는 것" to text.task,
        "푸는 차례" to "새로 배우는 소리를 둘 중에 고르는 ${TrainingRun.SHORT_RUN_COUNT}문제로 시작해, 배운 소리를 모두 섞어 풉니다."
            .takeIf { lesson.introductoryPairs.isNotEmpty() },
        "통과" to TrainingTask.Lesson(lesson).goal.let { "${it.passText} 많아도 ${it.limit}문제에서 끝납니다." },
        "복습" to progress?.reviewText,
        "본뜬 과정" to text.source,
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        fields.forEach { (label, value) ->
            if (value != null) MetaField(label = label, value = value, maxLines = Int.MAX_VALUE)
        }
    }
}

private val LessonProgress.reviewText: String
    get() = daysUntilReview?.let { "${LESSON_REVIEW_COUNT}번 중 ${reviewCount}번 마쳤습니다. 다음 복습은 ${dayTextOf(it)}입니다." }
        ?: "${LESSON_REVIEW_COUNT}번을 모두 마쳐 익힌 과입니다."

@Preview
@Composable
private fun LessonInfoViewPreview() {
    JellyTubeTheme {
        LessonInfoView(
            lesson = EarLesson.INTERVAL_FIFTH,
            progress = LessonProgress(passedAtMillis = 0, reviewCount = 1, daysUntilReview = 3),
        )
    }
}
