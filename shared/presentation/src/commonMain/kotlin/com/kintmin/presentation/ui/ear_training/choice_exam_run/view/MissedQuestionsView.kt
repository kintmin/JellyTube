package com.kintmin.presentation.ui.ear_training.choice_exam_run.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.presentation.ui.ear_training.choice_exam_run.ExamQuestion
import com.kintmin.presentation.ui.ear_training.choice_exam_run.answerText
import com.kintmin.presentation.ui.ear_training.choice_exam_run.answeredWith
import com.kintmin.presentation.ui.ear_training.choice_exam_run.examQuestionsOf
import com.kintmin.presentation.ui.ear_training.choice_exam_run.noteTextOf
import com.kintmin.presentation.ui.ear_training.common.kindName

/** 틀린 문제. 누르면 고른 답과 정답을 이어서 들려준다. [replayed] 는 지금 들려주고 있는 문제의 차례다. */
@Composable
internal fun MissedQuestionsView(questions: List<ExamQuestion>, replayed: Int?, onClickQuestion: (index: Int) -> Unit) {
    val misses = questions.withIndex().filter { (_, question) -> !question.asked.state.isCorrect }
    if (misses.isEmpty()) return
    Column {
        Column(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = "틀린 문제 ${misses.size}개", style = MaterialTheme.typography.titleMedium)
            Text(
                text = listOfNotNull("누르면 고른 답과 정답을 이어서 들려줍니다.", noteTextOf(misses.map { it.value })).joinToString(" "),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        misses.forEach { (index, question) ->
            MissedQuestionRow(
                number = index + 1,
                question = question,
                isSounding = replayed == index,
                onClick = { onClickQuestion(index) },
            )
        }
    }
}

@Composable
private fun MissedQuestionRow(number: Int, question: ExamQuestion, isSounding: Boolean, onClick: () -> Unit) {
    ActionRow(
        modifier = Modifier.semantics { if (isSounding) stateDescription = "재생 중, 누르면 멈춤" },
        title = "${number}번 ${question.lesson.questions.kindName}",
        description = question.answerText,
        onClick = onClick,
        trailing = {
            Icon(
                imageVector = if (isSounding) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = if (isSounding) MaterialTheme.colorScheme.tertiary else JellyTubeTheme.colors.contentSubtle,
            )
        },
    )
}

@Preview
@Composable
private fun MissedQuestionsViewPreview() {
    val questions = examQuestionsOf(stage = 1, seed = 1).take(3).map { it.answeredWith(0) }
    JellyTubeTheme { MissedQuestionsView(questions = questions, replayed = 1, onClickQuestion = {}) }
}

@Preview
@Composable
private fun MissedQuestionRowPreview() {
    val question = examQuestionsOf(stage = 1, seed = 1).first().answeredWith(0)
    JellyTubeTheme { MissedQuestionRow(number = 1, question = question, isSounding = true, onClick = {}) }
}
