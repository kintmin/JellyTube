package com.kintmin.presentation.ui.ear_training.exam_and_practice

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.CHOICE_EXAM_QUESTION_COUNT
import com.kintmin.domain.ear_training.rule.CHOICE_EXAM_STAGES
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.presentation.component.core.list.ActionRowNavigateIcon
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.ear_training.choice_exam_run.choiceExamNameOf
import com.kintmin.presentation.ui.ear_training.exam_and_practice.view.CustomPracticeRow
import org.koin.compose.viewmodel.koinViewModel

internal const val EXAM_AND_PRACTICE_NAME = "시험과 직접 만든 연습"

@Composable
fun ExamAndPracticeScreen(
    navigateToBack: () -> Unit,
    navigateToExam: (stage: Int) -> Unit,
    navigateToPracticeRun: (createdAtMillis: Long) -> Unit,
    navigateToPracticeEdit: (createdAtMillis: Long?) -> Unit,
) {
    val viewModel = koinViewModel<ExamAndPracticeViewModel>()
    val data by viewModel.uiState.collectAsStateWithLifecycle()
    val toaster = rememberToaster()
    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is ExamAndPracticeEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }
    ExamAndPracticeScreen(
        navigateToBack = navigateToBack,
        navigateToExam = navigateToExam,
        navigateToPracticeRun = navigateToPracticeRun,
        navigateToPracticeEdit = navigateToPracticeEdit,
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun ExamAndPracticeScreen(
    navigateToBack: () -> Unit,
    navigateToExam: (stage: Int) -> Unit,
    navigateToPracticeRun: (createdAtMillis: Long) -> Unit,
    navigateToPracticeEdit: (createdAtMillis: Long?) -> Unit,
    data: ExamAndPracticeUiState,
    sendIntent: (ExamAndPracticeIntent) -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = data.practiceToDelete != null,
        title = "연습 삭제",
        // 이름이 사용자 입력이라 조사를 붙이면 받침에서 비문이 된다.
        message = "'${data.practiceToDelete?.name.orEmpty()}' 연습을 지웁니다.\n풀었던 기록과 자란 길이는 그대로 남습니다.",
        confirmText = "삭제",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = { sendIntent(ExamAndPracticeIntent.OnConfirmDelete) },
        onDismiss = { sendIntent(ExamAndPracticeIntent.OnDismissDeleteDialog) },
    )
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = EXAM_AND_PRACTICE_NAME, onClickBack = navigateToBack) },
    ) { innerPadding ->
        val practices = data.practices ?: return@Scaffold
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
            ),
            contentPadding = PaddingValues(top = 8.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
        ) {
            item(key = "exams") { ExamHeader() }
            items(items = CHOICE_EXAM_STAGES, key = { "exam $it" }) { stage ->
                ExamRow(stage = stage, best = data.examBests[stage], onClick = { navigateToExam(stage) })
            }
            item(key = "practices") { SectionHeader(text = "직접 만든 연습", showDivider = true) }
            items(items = practices, key = { it.createdAtMillis }) { practice ->
                CustomPracticeRow(
                    practice = practice,
                    onClick = { navigateToPracticeRun(practice.createdAtMillis) },
                    onClickEdit = { navigateToPracticeEdit(practice.createdAtMillis) },
                    onClickDelete = { sendIntent(ExamAndPracticeIntent.OnClickDelete(practice)) },
                )
            }
            item(key = "new") {
                ActionRow(
                    icon = Icons.Rounded.Add,
                    title = "새 연습 만들기",
                    description = "음정, 화음, 계이름에서 묻는 소리와 들려주는 방식을 고릅니다".takeIf { practices.isEmpty() },
                    onClick = { navigateToPracticeEdit(null) },
                )
            }
        }
    }
}

@Composable
private fun ExamHeader() {
    Column {
        SectionHeader(text = "시험")
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(bottom = 4.dp),
            text = "배운 소리를 얼마나 알아듣는지 ${CHOICE_EXAM_QUESTION_COUNT}문제로 확인합니다.",
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.contentMuted,
        )
    }
}

@Composable
private fun ExamRow(stage: Int, best: Int?, onClick: () -> Unit) {
    ActionRow(
        title = choiceExamNameOf(stage),
        onClick = onClick,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (best != null) {
                    Text(text = "최고 ${best}점", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                }
                ActionRowNavigateIcon(contentDescription = null)
            }
        },
    )
}

@Preview
@Composable
private fun ExamAndPracticeScreenPreview() {
    JellyTubeTheme {
        ExamAndPracticeScreen(
            navigateToBack = {},
            navigateToExam = {},
            navigateToPracticeRun = {},
            navigateToPracticeEdit = {},
            data = ExamAndPracticeUiState(
                practices = listOf(
                    CustomPractice(
                        createdAtMillis = 0,
                        name = "연습 1",
                        questions = LessonQuestions.Pitches(PitchTest.RELATIVE_NOTE, Tonality.MAJOR),
                        listenLimit = null,
                        questionCount = 10,
                    ),
                ),
                examBests = mapOf(1 to 87),
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ExamHeaderPreview() {
    JellyTubeTheme { ExamHeader() }
}

@Preview
@Composable
private fun ExamRowPreview() {
    JellyTubeTheme { ExamRow(stage = 1, best = 87, onClick = {}) }
}
