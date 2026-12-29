package com.kintmin.presentation.ui.data_migration_share_melody_project

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.component.core.top_app_bar.SelectionTopAppBar
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.gesture.dragToSelect
import com.kintmin.presentation.ui.data_migration_share_melody_project.list.DataMigrationShareMelodyProjectListItemView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DataMigrationShareMelodyProjectScreen(
    navigateToBack: () -> Unit,
    navigateToSend: (projectIdList: List<Int>) -> Unit,
) {
    val viewModel = koinViewModel<DataMigrationShareMelodyProjectViewModel>()
    val uiState by viewModel.uiState.collectAsState()

    DataMigrationShareMelodyProjectScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        onClickSend = { navigateToSend(uiState.checkedProjectIdList) },
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun DataMigrationShareMelodyProjectScreen(
    uiState: DataMigrationShareMelodyProjectUiState,
    navigateToBack: () -> Unit,
    onClickSend: () -> Unit,
    sendIntent: (DataMigrationShareMelodyProjectIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            SelectionTopAppBar(
                title = "보낼 프로젝트 선택",
                selectedCount = uiState.checkedCount,
                onClickBack = navigateToBack,
                onClearSelection = {
                    sendIntent(DataMigrationShareMelodyProjectIntent.OnClickClearCheckedList)
                },
                selectedUnit = "개",
                actions = {
                    IconButton(
                        onClick = { sendIntent(DataMigrationShareMelodyProjectIntent.OnClickSelectAll) },
                    ) {
                        Icon(
                            imageVector = if (uiState.isAllChecked) Icons.Rounded.Deselect else Icons.Rounded.SelectAll,
                            contentDescription = if (uiState.isAllChecked) "전체 선택 해제" else "전체 선택",
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (uiState.checkedCount == 0) return@Scaffold
            BottomActionBar {
                BottomActionButton(
                    text = "${uiState.checkedCount}개 프로젝트 보내기",
                    onClick = onClickSend,
                    enabled = uiState.isSendEnabled,
                )
            }
        },
    ) { innerPadding ->
        if (uiState.projectList.isEmpty()) {
            EmptyStateView(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                icon = Icons.Rounded.Piano,
                title = "보낼 프로젝트가 없습니다",
                description = "음악 만들기 탭에서 만든 프로젝트를 보낼 수 있습니다",
            )
            return@Scaffold
        }
        val listState = rememberLazyListState()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .dragToSelect(
                    listState = listState,
                    selectableIds = uiState.selectableIdList,
                    checkedIds = uiState.checkedProjectIdList.toSet(),
                    onCheckedIdsChange = { sendIntent(DataMigrationShareMelodyProjectIntent.OnDragSelectItems(it)) },
                ),
            state = listState,
            contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding()),
        ) {
            items(
                count = uiState.projectList.size,
                key = { index -> uiState.projectList[index].id },
            ) { index ->
                val item = uiState.projectList[index]
                LaunchedEffect(item.id) { sendIntent(DataMigrationShareMelodyProjectIntent.OnShowProject(item.id)) }
                DataMigrationShareMelodyProjectListItemView(
                    modifier = Modifier.height(64.dp),
                    data = item,
                    onClick = {
                        sendIntent(DataMigrationShareMelodyProjectIntent.OnClickProjectItem(item.id))
                    },
                )
            }
        }
    }
}

@Preview
@Composable
private fun DataMigrationShareMelodyProjectScreenPreview() {
    JellyTubeTheme {
        DataMigrationShareMelodyProjectScreen(
            uiState = DataMigrationShareMelodyProjectUiState.getMock(),
            navigateToBack = {},
            onClickSend = {},
            sendIntent = {},
        )
    }
}
