package com.kintmin.presentation.ui.data_migration_share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.presentation.component.core.list.ActionRowNavigateIcon
import com.kintmin.presentation.component.core.card.NoticeCard
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DataMigrationShareScreen(
    navigateToBack: () -> Unit,
    navigateToReceive: () -> Unit,
    navigateToSync: () -> Unit,
    navigateToPlaylistSelect: () -> Unit,
    navigateToAudioMediaSelect: () -> Unit,
    navigateToMelodyProjectSelect: () -> Unit,
) {
    val viewModel = koinViewModel<DataMigrationShareViewModel>()
    val uiState by viewModel.uiState.collectAsState()

    DataMigrationShareScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        navigateToReceive = navigateToReceive,
        navigateToSync = navigateToSync,
        navigateToPlaylistSelect = navigateToPlaylistSelect,
        navigateToAudioMediaSelect = navigateToAudioMediaSelect,
        navigateToMelodyProjectSelect = navigateToMelodyProjectSelect,
    )
}

@Composable
fun DataMigrationShareScreen(
    uiState: DataMigrationShareUiState,
    navigateToBack: () -> Unit,
    navigateToReceive: () -> Unit,
    navigateToSync: () -> Unit,
    navigateToPlaylistSelect: () -> Unit,
    navigateToAudioMediaSelect: () -> Unit,
    navigateToMelodyProjectSelect: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "다른 폰과 옮기기", onClickBack = navigateToBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionHeader(text = "받을 때")
            ActionRow(
                title = "다른 폰에서 받기",
                icon = Icons.Rounded.Download,
                description = "기기를 바꿀 때도 새 폰에서 이것을 누릅니다.",
                onClick = navigateToReceive,
                trailing = { ActionRowNavigateIcon(contentDescription = "받기 화면으로 이동") },
            )
            SectionHeader(text = "보낼 때", showDivider = true)
            ActionRow(
                title = "플레이리스트 보내기",
                icon = Icons.Rounded.LibraryMusic,
                description = "고른 플레이리스트와 그 안의 곡만 보냅니다.",
                onClick = navigateToPlaylistSelect,
                trailing = { ActionRowNavigateIcon(contentDescription = "플레이리스트 선택 화면으로 이동") },
            )
            ActionRow(
                title = "곡 보내기",
                icon = Icons.Rounded.MusicNote,
                description = "고른 곡만 보냅니다. 받는 기기가 담을 플레이리스트를 정합니다.",
                onClick = navigateToAudioMediaSelect,
                trailing = { ActionRowNavigateIcon(contentDescription = "곡 선택 화면으로 이동") },
            )
            ActionRow(
                title = "음악 만들기 프로젝트 보내기",
                icon = Icons.Rounded.Piano,
                description = "고른 프로젝트를 얹은 음원과 함께 보냅니다. 받는 기기에서 이어서 고칠 수 있습니다.",
                onClick = navigateToMelodyProjectSelect,
                trailing = { ActionRowNavigateIcon(contentDescription = "프로젝트 선택 화면으로 이동") },
            )
            SectionHeader(text = "기기를 바꿀 때", showDivider = true)
            ActionRow(
                title = "새 폰으로 전부 보내기",
                icon = Icons.Rounded.PhonelinkSetup,
                description = "곡, 플레이리스트, 즐겨찾기, 음악 만들기 프로젝트, 설정, 걸음 기록까지 전부 보냅니다. 받는 기기에 있던 것은 그대로 두고 합칩니다.",
                onClick = navigateToSync,
                trailing = { ActionRowNavigateIcon(contentDescription = "전부 보내기 시작 화면으로 이동") },
            )

            if (!uiState.showsSecretNotice) return@Column
            Column(modifier = Modifier.padding(horizontal = screenHorizontalMargin)) {
                NoticeCard(
                    icon = Icons.Rounded.Lock,
                    title = "비밀 플레이리스트도 함께 갑니다",
                    text = "비밀모드가 켜져 있어 비밀 플레이리스트 ${uiState.secretPlaylistCount}개가 보낼 것에 들어갑니다. " +
                        "받는 기기는 비밀모드를 켜지 않아도 함께 받을지 고를 수 있고, 받은 뒤에는 그 기기의 비밀모드에서 보입니다.",
                )
            }
        }
    }
}

@Preview
@Composable
private fun DataMigrationShareScreenPreview() {
    JellyTubeTheme {
        DataMigrationShareScreen(
            uiState = DataMigrationShareUiState.getMock(),
            navigateToBack = {},
            navigateToReceive = {},
            navigateToSync = {},
            navigateToPlaylistSelect = {},
            navigateToAudioMediaSelect = {},
            navigateToMelodyProjectSelect = {},
        )
    }
}
