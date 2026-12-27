package com.kintmin.presentation.ui.ear_training.custom_practice_edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.component.dialog.EditExitDialog
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.ear_training.custom_practice_edit.view.PracticeOptionsView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CustomPracticeEditScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<CustomPracticeEditViewModel>()
    val data by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                CustomPracticeEditEvent.NavigateToBack -> navigateToBack()
                is CustomPracticeEditEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }
    CustomPracticeEditScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun CustomPracticeEditScreen(
    navigateToBack: () -> Unit,
    data: CustomPracticeEditUiState,
    sendIntent: (CustomPracticeEditIntent) -> Unit,
) {
    var isExitDialogVisible by remember { mutableStateOf(false) }
    val leave = { if (data.isChanged) isExitDialogVisible = true else navigateToBack() }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = data.isChanged,
    ) {
        leave()
    }
    EditExitDialog(
        isShow = isExitDialogVisible,
        onDismiss = { isExitDialogVisible = false },
        onDiscard = navigateToBack,
        onSave = { sendIntent(CustomPracticeEditIntent.OnClickSave) },
        isSaveEnabled = data.draft?.canSave == true,
    )
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = if (data.isNew) "연습 만들기" else "연습 고치기", onClickBack = leave) },
        bottomBar = {
            BottomActionBar {
                BottomActionButton(
                    text = "저장",
                    enabled = data.draft?.canSave == true,
                    onClick = { sendIntent(CustomPracticeEditIntent.OnClickSave) },
                )
            }
        },
    ) { innerPadding ->
        val draft = data.draft ?: return@Scaffold
        val layoutDirection = LocalLayoutDirection.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                )
                .imePadding()
                .verticalScroll(rememberScrollState()),
        ) {
            PracticeOptionsView(draft = draft, sendIntent = sendIntent)
            Spacer(Modifier.height(innerPadding.calculateBottomPadding()))
        }
    }
}

@Preview
@Composable
private fun CustomPracticeEditScreenPreview() {
    JellyTubeTheme {
        CustomPracticeEditScreen(
            navigateToBack = {},
            data = CustomPracticeEditUiState(isNew = true, initial = CustomPracticeDraft(name = "연습 1")),
            sendIntent = {},
        )
    }
}
