package com.kintmin.presentation.ui.music_making

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.music_making.project.ProjectDialogs
import com.kintmin.presentation.ui.music_making.project.ProjectRow
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MusicMakingScreen(
    navigateToBack: () -> Unit,
    navigateToChordStudio: (startsFromTheme: Boolean) -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
) {
    val viewModel = koinViewModel<MelodyProjectsViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is MelodyProjectsEvent.NavigateToMelodyEdit -> navigateToMelodyEdit(event.projectId)
                is MelodyProjectsEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }

    MusicMakingScreen(
        navigateToBack = navigateToBack,
        navigateToChordStudio = navigateToChordStudio,
        uiState = uiState,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun MusicMakingScreen(
    navigateToBack: () -> Unit,
    navigateToChordStudio: (startsFromTheme: Boolean) -> Unit,
    uiState: MelodyProjectsUiState,
    sendIntent: (MelodyProjectsIntent) -> Unit,
) {
    ProjectDialogs(uiState = uiState, sendIntent = sendIntent)

    val isSideBySide = isLandscapeWindow()
    val topBar = @Composable { DetailTopAppBar(title = "음악 만들기", onClickBack = navigateToBack) }
    val entries = @Composable {
        MakingEntriesView(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin),
            onClickTheme = { navigateToChordStudio(true) },
            onClickChord = { navigateToChordStudio(false) },
            onClickMelody = { sendIntent(MelodyProjectsIntent.OnClickCreate) },
        )
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { if (!isSideBySide) topBar() },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val contentModifier = Modifier.fillMaxSize().padding(
            start = innerPadding.calculateStartPadding(layoutDirection),
            top = innerPadding.calculateTopPadding(),
            end = innerPadding.calculateEndPadding(layoutDirection),
        ).consumeWindowInsets(innerPadding)
        val listPadding = PaddingValues(top = 8.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp)
        if (isSideBySide) {
            Row(modifier = contentModifier) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    topBar()
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(listPadding)) { entries() }
                }
                LazyColumn(modifier = Modifier.weight(1f).fillMaxHeight(), contentPadding = listPadding) {
                    projectItems(uiState = uiState, sendIntent = sendIntent)
                }
            }
        } else {
            LazyColumn(modifier = contentModifier, contentPadding = listPadding) {
                item(key = "entries") { Box(modifier = Modifier.padding(bottom = 20.dp)) { entries() } }
                projectItems(uiState = uiState, sendIntent = sendIntent)
            }
        }
    }
}

private fun LazyListScope.projectItems(uiState: MelodyProjectsUiState, sendIntent: (MelodyProjectsIntent) -> Unit) {
    val projectList = uiState.projectList ?: return
    if (projectList.isEmpty()) {
        item(key = "empty") {
            EmptyStateView(
                modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
                icon = Icons.Rounded.Piano,
                title = "아직 만든 것이 없습니다",
                description = "무엇으로든 시작하면 저절로 저장되어 여기에 모입니다",
            )
        }
        return
    }
    item(key = "filter") { ProjectFilter(uiState = uiState, sendIntent = sendIntent) }
    val shownList = uiState.listOf(uiState.filter)
    if (shownList.isEmpty()) {
        item(key = "empty") {
            EmptyStateView(
                modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
                icon = Icons.Rounded.Piano,
                title = "만드는 중인 것이 없습니다",
                description = "곡으로 저장한 프로젝트는 전체에서 볼 수 있습니다",
            )
        }
    }
    items(items = shownList, key = { it.id }) { project ->
        ProjectRow(project = project, sendIntent = sendIntent)
    }
}

@Composable
private fun ProjectFilter(uiState: MelodyProjectsUiState, sendIntent: (MelodyProjectsIntent) -> Unit) {
    Column {
        SectionHeader(text = "프로젝트")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = screenHorizontalMargin),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OptionChips(
                options = MelodyProjectsUiState.Filter.entries,
                selected = uiState.filter,
                labelOf = { it.label },
                onSelect = { sendIntent(MelodyProjectsIntent.OnSelectFilter(it)) },
                countOf = { uiState.listOf(it).size },
                countNoun = "프로젝트",
            )
        }
    }
}

@Preview
@Composable
private fun MusicMakingScreenPreview() {
    JellyTubeTheme {
        MusicMakingScreen(
            navigateToBack = {},
            navigateToChordStudio = {},
            uiState = MelodyProjectsUiState.getMock().copy(selectedFilter = MelodyProjectsUiState.Filter.ALL),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun MusicMakingScreenEmptyPreview() {
    JellyTubeTheme {
        MusicMakingScreen(
            navigateToBack = {},
            navigateToChordStudio = {},
            uiState = MelodyProjectsUiState(projectList = emptyList()),
            sendIntent = {},
        )
    }
}
