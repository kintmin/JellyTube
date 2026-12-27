package com.kintmin.presentation.ui.ear_training.choice_exam_run.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.ProgressBar
import com.kintmin.presentation.ui.ear_training.choice_exam_run.ExamQuestion
import com.kintmin.presentation.ui.ear_training.choice_exam_run.examQuestionsOf
import com.kintmin.presentation.ui.ear_training.common.kindName

/** 종류마다 맞힌 수. */
@Composable
internal fun ExamKindScoresView(questions: List<ExamQuestion>, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        questions.groupBy { it.lesson }.forEach { (lesson, sameKind) ->
            KindScore(name = lesson.questions.kindName, correctCount = sameKind.count { it.asked.state.isCorrect }, count = sameKind.size)
        }
    }
}

@Composable
private fun KindScore(name: String, correctCount: Int, count: Int) {
    Column(
        modifier = Modifier.clearAndSetSemantics { contentDescription = "$name ${count}문제 중 ${correctCount}개 맞힘" },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(modifier = Modifier.weight(1f), text = name, style = MaterialTheme.typography.bodyLarge)
            Text(text = "$correctCount/$count", style = MaterialTheme.typography.labelLarge, color = JellyTubeTheme.colors.contentSubtle)
        }
        ProgressBar(modifier = Modifier.fillMaxWidth(), progress = correctCount.toFloat() / count)
    }
}

@Preview
@Composable
private fun ExamKindScoresViewPreview() {
    JellyTubeTheme { ExamKindScoresView(questions = examQuestionsOf(stage = 1, seed = 1)) }
}

@Preview
@Composable
private fun KindScorePreview() {
    JellyTubeTheme { KindScore(name = "음정", correctCount = 5, count = 6) }
}
