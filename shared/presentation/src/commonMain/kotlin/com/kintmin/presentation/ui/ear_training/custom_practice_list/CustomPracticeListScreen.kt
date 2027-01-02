package com.kintmin.presentation.ui.ear_training.custom_practice_list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.ear_training.custom_practice_list.view.CustomPracticeRow
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CustomPracticeListScreen(
    navigateToBack: () -> Unit,
    navigateToPracticeRun: (createdAtMillis: Long) -> Unit,
    navigateToPracticeEdit: (createdAtMillis: Long?) -> Unit,
) {
    val viewModel = koinViewModel<CustomPracticeListViewModel>()
    val data by viewModel.uiState.collectAsStateWithLifecycle()
    val toaster = rememberToaster()
    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is CustomPracticeListEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }
    CustomPracticeListScreen(
        navigateToBack = navigateToBack,
        navigateToPracticeRun = navigateToPracticeRun,
        navigateToPracticeEdit = navigateToPracticeEdit,
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun CustomPracticeListScreen(
    navigateToBack: () -> Unit,
    navigateToPracticeRun: (createdAtMillis: Long) -> Unit,
    navigateToPracticeEdit: (createdAtMillis: Long?) -> Unit,
    data: CustomPracticeListUiState,
    sendIntent: (CustomPracticeListIntent) -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = data.practiceToDelete != null,
        title = "연습 삭제",
        // 이름이 사용자 입력이라 조사를 붙이면 받침에서 비문이 된다.
        message = "'${data.practiceToDelete?.name.orEmpty()}' 연습을 지웁니다.\n풀었던 기록과 자란 길이는 그대로 남습니다.",
        confirmText = "삭제",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = { sendIntent(CustomPracticeListIntent.OnConfirmDelete) },
        onDismiss = { sendIntent(CustomPracticeListIntent.OnDismissDeleteDialog) },
    )
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = CUSTOM_PRACTICE_NAME, onClickBack = navigateToBack) },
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
            items(items = practices, key = { it.createdAtMillis }) { practice ->
                CustomPracticeRow(
                    practice = practice,
                    onClick = { navigateToPracticeRun(practice.createdAtMillis) },
                    onClickEdit = { navigateToPracticeEdit(practice.createdAtMillis) },
                    onClickDelete = { sendIntent(CustomPracticeListIntent.OnClickDelete(practice)) },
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

@Preview
@Composable
private fun CustomPracticeListScreenPreview() {
    JellyTubeTheme {
        CustomPracticeListScreen(
            navigateToBack = {},
            navigateToPracticeRun = {},
            navigateToPracticeEdit = {},
            data = CustomPracticeListUiState(
                practices = listOf(
                    CustomPractice(
                        createdAtMillis = 0,
                        name = "연습 1",
                        questions = LessonQuestions.Pitches(PitchTest.RELATIVE_NOTE, Tonality.MAJOR),
                        listenLimit = null,
                        questionCount = 10,
                    ),
                ),
            ),
            sendIntent = {},
        )
    }
}
