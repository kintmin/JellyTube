package com.kintmin.presentation.ui.lyrics_edit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.presentation.component.dialog.EditExitDialog
import com.kintmin.presentation.designsystem.component.BottomActionBar
import com.kintmin.presentation.designsystem.component.BottomActionButton
import com.kintmin.presentation.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.lyrics_edit.bottom_sheet.TimePickerBottomSheet
import com.kintmin.presentation.ui.lyrics_edit.list_item.LyricsEditItemView
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LyricsEditScreen(
    navigateToBack: () -> Unit,
) {
    val viewModel = koinViewModel<LyricsEditViewModel>()
    val data by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is LyricsEditEvent.ShowToast ->
                    toaster.show(event.message)

                LyricsEditEvent.NavigateToBack -> navigateToBack()

                // 되돌리기는 마지막 삭제 한 건만 가능하므로 이전 스낵바는 걷어낸다.
                LyricsEditEvent.ShowUndoDeleteRow -> scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = "줄을 삭제했습니다.",
                        actionLabel = "되돌리기",
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.sendIntent(LyricsEditIntent.OnUndoDeleteRow)
                    }
                }
            }
        }
    }

    LyricsEditScreen(
        navigateToBack = navigateToBack,
        data = data,
        snackbarHostState = snackbarHostState,
        sendIntent = viewModel::sendIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsEditScreen(
    navigateToBack: () -> Unit,
    data: LyricsEditUiState,
    snackbarHostState: SnackbarHostState,
    sendIntent: (LyricsEditIntent) -> Unit,
) {
    val listState = rememberLazyListState()

    var showExitDialog by remember { mutableStateOf(false) }
    val onBackPressed = {
        if (data.isDirty) showExitDialog = true else navigateToBack()
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = data.isDirty,
    ) {
        showExitDialog = true
    }

    EditExitDialog(
        isShow = showExitDialog,
        onDismiss = { showExitDialog = false },
        onDiscard = navigateToBack,
        onSave = { sendIntent(LyricsEditIntent.OnClickSave) },
    )

    var pickerRowId by remember { mutableStateOf<Int?>(null) }

    // 옮겨 가는 줄은 위치 애니메이션을 끈다. 켜 두면 화면 밖 새 자리로 날아가는 동안 스크롤이
    // 따라가 줄이 화면 위를 가로지르며 깜박인다.
    var movedRowId by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(movedRowId) {
        val index = data.rows.indexOfFirst { it.id == movedRowId }
        if (index >= 0) listState.animateScrollToItem(index)
        movedRowId = null
    }
    val pickerRow = data.rows.firstOrNull { it.id == pickerRowId }
    if (pickerRow != null) {
        TimePickerBottomSheet(
            initialTimeMs = pickerRow.timeMs,
            audioDurationMs = data.durationMs.takeIf { it > 0 },
            onConfirm = { timeMs ->
                sendIntent(LyricsEditIntent.OnChangeTime(pickerRow.id, timeMs))
                movedRowId = pickerRow.id
                pickerRowId = null
            },
            onDismissRequest = { pickerRowId = null },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = data.title.ifBlank { "가사 편집" },
                onClickBack = onBackPressed,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (data.isDirty || data.isSaving) {
                BottomActionBar {
                    BottomActionButton(
                        text = if (data.isSaving) "저장 중…" else "저장",
                        enabled = !data.isSaving,
                        onClick = { sendIntent(LyricsEditIntent.OnClickSave) },
                    )
                }
            }
        },
    ) { innerPadding ->
        if (data.isLoading) {
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = JellyTubeProgressIndicatorDefaults.color)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .fillMaxSize(),
        ) {
            if (data.canSplit) {
                OutlinedButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
                    colors = JellyTubeButtonColors.secondary(),
                    onClick = { sendIntent(LyricsEditIntent.OnSplitByNewline) },
                ) {
                    Text("줄넘김 기준으로 가사 쪼개기")
                }
            }

            // 입력 칸이 가렸는지는 뷰포트 기준으로 판정된다. contentPadding 만으로는 따라 올라오지 않는다.
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                state = listState,
                contentPadding = PaddingValues(top = 8.dp, bottom = innerPadding.calculateBottomPadding() + 8.dp),
            ) {
                itemsIndexed(
                    items = data.rows,
                    key = { _, item -> item.id },
                ) { _, row ->
                    LyricsEditItemView(
                        modifier = if (row.id == movedRowId) {
                            Modifier.animateItem(placementSpec = null)
                        } else {
                            Modifier.animateItem()
                        },
                        row = row,
                        showTranslation = data.hasTranslation,
                        showTransliteration = data.hasTransliteration,
                        onClickTime = { pickerRowId = it },
                        onChangeText = { id, text -> sendIntent(LyricsEditIntent.OnChangeText(id, text)) },
                        onChangeTranslation = { id, text -> sendIntent(LyricsEditIntent.OnChangeTranslation(id, text)) },
                        onChangeTransliteration = { id, text -> sendIntent(LyricsEditIntent.OnChangeTransliteration(id, text)) },
                        onAddRowBelow = { sendIntent(LyricsEditIntent.OnAddRowBelow(it)) },
                        onDeleteRow = { sendIntent(LyricsEditIntent.OnDeleteRow(it)) },
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun LyricsEditScreenPreview() {
    JellyTubeTheme {
        LyricsEditScreen(
            navigateToBack = {},
            data = LyricsEditUiState.getMock(),
            snackbarHostState = remember { SnackbarHostState() },
            sendIntent = {},
        )
    }
}
