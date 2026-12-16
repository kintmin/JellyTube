package com.kintmin.presentation.ui.karaoke_search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.component.list.EmptyStateView
import com.kintmin.presentation.designsystem.component.text_field.FloatingSearchFieldHeight
import com.kintmin.presentation.designsystem.component.text_field.SearchField
import com.kintmin.presentation.designsystem.component.text_field.floatingField
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.ui.karaoke_search.list_item.KaraokeSearchItemView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun KaraokeSearchScreen(
    navigateToBack: () -> Unit,
) {
    val viewModel = koinViewModel<KaraokeSearchViewModel>()
    val data by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                KaraokeSearchEvent.NavigateBack -> navigateToBack()
            }
        }
    }

    KaraokeSearchScreen(
        navigateToBack = navigateToBack,
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaraokeSearchScreen(
    navigateToBack: () -> Unit,
    data: KaraokeSearchUiState,
    sendIntent: (KaraokeSearchIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = "TJ 노래방 번호 찾기",
                onClickBack = { navigateToBack() },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = FloatingSearchFieldHeight),
            ) {
                when {
                    data.isLoading -> {
                        item(key = "loading") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CircularProgressIndicator(color = JellyTubeProgressIndicatorDefaults.color)
                                Text(
                                    modifier = Modifier.padding(top = 12.dp),
                                    text = "검색 중…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    data.isEmptyResult -> {
                        item(key = "empty") {
                            EmptyStateView(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 48.dp),
                                icon = Icons.Rounded.SearchOff,
                                title = "검색 결과가 없습니다",
                            )
                        }
                    }

                    else -> {
                        items(
                            items = data.results,
                            key = { item -> item.id },
                        ) { item ->
                            KaraokeSearchItemView(
                                item = item,
                                onClick = { sendIntent(KaraokeSearchIntent.OnClickResult(item)) },
                            )
                        }
                    }
                }
            }
            SearchField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = screenHorizontalMargin, vertical = 8.dp)
                    .floatingField(),
                value = data.query,
                placeholder = "노래 제목으로 검색",
                onValueChange = { sendIntent(KaraokeSearchIntent.OnChangeQuery(it)) },
                onSearch = { sendIntent(KaraokeSearchIntent.OnClickSearch) },
            )
        }
    }

    JellyTubeConfirmDialog(
        showDialog = data.isConfirmingExternalSearch,
        title = "비밀 곡의 노래방 번호를 찾을까요?",
        message = "번호를 찾으려면 이 곡의 제목이 노래방 번호 검색 서비스로 전달됩니다.",
        confirmText = "검색",
        onConfirm = { sendIntent(KaraokeSearchIntent.OnConfirmExternalSearch) },
        onDismiss = { sendIntent(KaraokeSearchIntent.OnDismissExternalSearch) },
        dismissText = "찾지 않기",
    )
}

@Preview
@Composable
private fun KaraokeSearchScreenPreview() {
    JellyTubeTheme {
        KaraokeSearchScreen(
            navigateToBack = {},
            data = KaraokeSearchUiState.getMock(),
            sendIntent = {},
        )
    }
}
