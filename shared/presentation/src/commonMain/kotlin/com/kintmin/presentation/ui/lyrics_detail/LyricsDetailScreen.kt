package com.kintmin.presentation.ui.lyrics_detail

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.BottomActionBar
import com.kintmin.presentation.designsystem.component.BottomActionButton
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.lyrics_detail.list_item.LyricsDetailLineView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LyricsDetailScreen(
    navigateToBack: () -> Unit,
    navigateToLyricsViewer: (audioMediaId: Int) -> Unit,
) {
    val viewModel = koinViewModel<LyricsDetailViewModel>()
    val data by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is LyricsDetailEvent.ShowToast ->
                    toaster.show(event.message)

                is LyricsDetailEvent.NavigateToLyricsViewer ->
                    navigateToLyricsViewer(event.audioMediaId)
            }
        }
    }

    LyricsDetailScreen(
        navigateToBack = navigateToBack,
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsDetailScreen(
    navigateToBack: () -> Unit,
    data: LyricsDetailUiState,
    sendIntent: (LyricsDetailIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = listOf(data.trackName, data.artistName)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                            .ifBlank { "가사" },
                onClickBack = { navigateToBack() },
            )
        },
        bottomBar = {
            BottomActionBar {
                BottomActionButton(
                    text = if (data.isApplying) "적용 중…" else "현재 음원에 해당 가사 적용",
                    enabled = !data.isApplying,
                    onClick = { sendIntent(LyricsDetailIntent.OnClickApply) },
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = 16.dp + innerPadding.calculateBottomPadding(),
            ),
        ) {
            when {
                data.isSynced && data.syncedLines.isNotEmpty() -> itemsIndexed(
                    items = data.syncedLines,
                    key = { index, _ -> index },
                ) { _, line ->
                    LyricsDetailLineView(line)
                }

                data.isSynced -> item(key = "empty-synced-lyrics") {
                    Text(
                        text = "표시할 가사가 없습니다.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }

                else -> item(key = "lyrics") {
                    Text(
                        text = data.plainLyrics.ifBlank { "표시할 가사가 없습니다." },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun LyricsDetailScreenPreview() {
    JellyTubeTheme {
        LyricsDetailScreen(
            navigateToBack = {},
            data = LyricsDetailUiState.getMock(),
            sendIntent = {},
        )
    }
}
