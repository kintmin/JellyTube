package com.kintmin.presentation.ui.music_making

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.Palette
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
import com.kintmin.presentation.component.core.card.EntryCard
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "음악 만들기", onClickBack = navigateToBack) },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
            ),
            contentPadding = PaddingValues(top = 8.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
        ) {
            item(key = "entries") {
                MakingEntries(
                    onClickTheme = { navigateToChordStudio(true) },
                    onClickChord = { navigateToChordStudio(false) },
                    onClickMelody = { sendIntent(MelodyProjectsIntent.OnClickCreate) },
                )
            }
            val projectList = uiState.projectList ?: return@LazyColumn
            if (projectList.isEmpty()) {
                item(key = "empty") {
                    EmptyStateView(
                        modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                        icon = Icons.Rounded.Piano,
                        title = "아직 만든 것이 없습니다",
                        description = "위에서 하나를 골라 시작하면 저절로 저장되어 여기에 모입니다",
                    )
                }
                return@LazyColumn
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
    }
}

@Composable
private fun MakingEntries(onClickTheme: () -> Unit, onClickChord: () -> Unit, onClickMelody: () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = screenHorizontalMargin),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EntryCard(modifier = Modifier.weight(1f), icon = Icons.Rounded.Palette, title = "테마로 곡 만들기", onClick = onClickTheme)
            EntryCard(modifier = Modifier.weight(1f), icon = Icons.Rounded.Interests, title = "화음 만들기", onClick = onClickChord)
        }
        EntryCard(modifier = Modifier.fillMaxWidth(), icon = Icons.Rounded.Piano, title = "멜로디 만들기", onClick = onClickMelody)
    }
}

@Composable
private fun ProjectFilter(uiState: MelodyProjectsUiState, sendIntent: (MelodyProjectsIntent) -> Unit) {
    Column(modifier = Modifier.padding(top = 20.dp)) {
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
