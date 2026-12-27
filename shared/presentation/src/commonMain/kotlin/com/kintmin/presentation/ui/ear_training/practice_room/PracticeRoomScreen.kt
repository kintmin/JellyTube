package com.kintmin.presentation.ui.ear_training.practice_room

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
import androidx.compose.material.icons.rounded.BarChart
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
import com.kintmin.domain.ear_training.rule.choiceExamLessonsOf
import com.kintmin.presentation.component.core.AccentTextButton
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.presentation.component.core.list.ActionRowNavigateIcon
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.ear_training.common.kindName
import com.kintmin.presentation.ui.ear_training.practice_room.view.CustomPracticeRow
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PracticeRoomScreen(
    navigateToBack: () -> Unit,
    navigateToPracticeRun: (createdAtMillis: Long) -> Unit,
    navigateToPracticeEdit: (createdAtMillis: Long?) -> Unit,
    navigateToExam: (stage: Int) -> Unit,
    navigateToStatistics: () -> Unit,
) {
    val viewModel = koinViewModel<PracticeRoomViewModel>()
    val data by viewModel.uiState.collectAsStateWithLifecycle()
    val toaster = rememberToaster()
    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is PracticeRoomEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }
    PracticeRoomScreen(
        navigateToBack = navigateToBack,
        navigateToPracticeRun = navigateToPracticeRun,
        navigateToPracticeEdit = navigateToPracticeEdit,
        navigateToExam = navigateToExam,
        navigateToStatistics = navigateToStatistics,
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun PracticeRoomScreen(
    navigateToBack: () -> Unit,
    navigateToPracticeRun: (createdAtMillis: Long) -> Unit,
    navigateToPracticeEdit: (createdAtMillis: Long?) -> Unit,
    navigateToExam: (stage: Int) -> Unit,
    navigateToStatistics: () -> Unit,
    data: PracticeRoomUiState,
    sendIntent: (PracticeRoomIntent) -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = data.practiceToDelete != null,
        title = "연습 삭제",
        // 이름이 사용자 입력이라 조사를 붙이면 받침에서 비문이 된다.
        message = "'${data.practiceToDelete?.name.orEmpty()}' 연습을 지웁니다.\n풀었던 기록과 자란 길이는 그대로 남습니다.",
        confirmText = "삭제",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = { sendIntent(PracticeRoomIntent.OnConfirmDelete) },
        onDismiss = { sendIntent(PracticeRoomIntent.OnDismissDeleteDialog) },
    )
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = PRACTICE_ROOM_NAME, onClickBack = navigateToBack) },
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
            item(key = "practices") {
                SectionHeader(
                    text = "직접 만든 연습",
                    action = {
                        if (practices.isEmpty()) return@SectionHeader
                        AccentTextButton(text = "새로 만들기", onClick = { navigateToPracticeEdit(null) }, icon = Icons.Rounded.Add)
                    },
                )
            }
            items(items = practices, key = { it.createdAtMillis }) { practice ->
                CustomPracticeRow(
                    practice = practice,
                    onClick = { navigateToPracticeRun(practice.createdAtMillis) },
                    onClickEdit = { navigateToPracticeEdit(practice.createdAtMillis) },
                    onClickDelete = { sendIntent(PracticeRoomIntent.OnClickDelete(practice)) },
                )
            }
            if (practices.isEmpty()) {
                item(key = "new") {
                    ActionRow(
                        icon = Icons.Rounded.Add,
                        title = "새 연습 만들기",
                        description = "음정, 화음, 계이름에서 묻는 소리와 들려주는 방식을 고릅니다",
                        onClick = { navigateToPracticeEdit(null) },
                    )
                }
            }
            item(key = "exams") { ExamHeader() }
            items(items = CHOICE_EXAM_STAGES, key = { "exam $it" }) { stage ->
                ExamRow(stage = stage, best = data.examBests[stage], onClick = { navigateToExam(stage) })
            }
            item(key = "statistics") {
                SectionHeader(text = "통계", showDivider = true)
                ActionRow(
                    icon = Icons.Rounded.BarChart,
                    title = "무엇을 무엇으로 들었나",
                    description = "자주 헷갈린 소리, 답하는 데 걸린 시간, 주마다 맞힌 비율을 봅니다",
                    onClick = navigateToStatistics,
                    trailing = { ActionRowNavigateIcon(contentDescription = null) },
                )
            }
        }
    }
}

@Composable
private fun ExamHeader() {
    Column {
        SectionHeader(text = "듣고 고르기 시험", showDivider = true)
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(bottom = 4.dp),
            text = "문제마다 한 번만 들려주고, 채점은 ${CHOICE_EXAM_QUESTION_COUNT}문제를 모두 푼 뒤에 합니다.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ExamRow(stage: Int, best: Int?, onClick: () -> Unit) {
    ActionRow(
        title = choiceExamNameOf(stage),
        description = choiceExamLessonsOf(stage).distinct().joinToString { it.questions.kindName },
        onClick = onClick,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (best != null) {
                    Text(
                        text = "최고 ${best}점",
                        style = MaterialTheme.typography.labelLarge,
                        color = JellyTubeTheme.colors.contentSubtle,
                    )
                }
                ActionRowNavigateIcon(contentDescription = null)
            }
        },
    )
}

@Preview
@Composable
private fun PracticeRoomScreenPreview() {
    JellyTubeTheme {
        PracticeRoomScreen(
            navigateToBack = {},
            navigateToPracticeRun = {},
            navigateToPracticeEdit = {},
            navigateToExam = {},
            navigateToStatistics = {},
            data = PracticeRoomUiState(
                practices = listOf(
                    CustomPractice(
                        createdAtMillis = 0,
                        name = "연습 1",
                        questions = LessonQuestions.Pitches(PitchTest.RELATIVE_NOTE, Tonality.MAJOR),
                        listenLimit = null,
                        questionCount = 10,
                    ),
                ),
                examBests = mapOf(1 to 90),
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
    JellyTubeTheme { ExamRow(stage = 1, best = 90, onClick = {}) }
}
