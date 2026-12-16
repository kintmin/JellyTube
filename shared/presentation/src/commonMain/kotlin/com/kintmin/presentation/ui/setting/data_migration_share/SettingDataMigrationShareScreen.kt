package com.kintmin.presentation.ui.setting.data_migration_share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.list.SectionHeader
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.ui.setting.section.SettingItemView
import com.kintmin.presentation.ui.setting.section.SettingNavigateIcon
import com.kintmin.presentation.ui.setting.section.SettingNoticeCardView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingDataMigrationShareScreen(
    navigateToBack: () -> Unit,
    navigateToSync: () -> Unit,
    navigateToPlaylistSelect: () -> Unit,
    navigateToAudioMediaSelect: () -> Unit,
) {
    val viewModel = koinViewModel<SettingDataMigrationShareViewModel>()
    val uiState by viewModel.uiState.collectAsState()

    SettingDataMigrationShareScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        navigateToSync = navigateToSync,
        navigateToPlaylistSelect = navigateToPlaylistSelect,
        navigateToAudioMediaSelect = navigateToAudioMediaSelect,
    )
}

@Composable
fun SettingDataMigrationShareScreen(
    uiState: SettingDataMigrationShareUiState,
    navigateToBack: () -> Unit,
    navigateToSync: () -> Unit,
    navigateToPlaylistSelect: () -> Unit,
    navigateToAudioMediaSelect: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "다른 기기로 데이터 보내기", onClickBack = navigateToBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionHeader(text = "기기를 바꿀 때")
            SettingItemView(
                title = "기기 옮기기",
                icon = Icons.Rounded.PhonelinkSetup,
                description = "곡, 플레이리스트, 즐겨찾기, 설정, 걸음 기록까지 전부 보냅니다. 받는 기기에 있던 것은 그대로 두고 합칩니다.",
                onClick = navigateToSync,
                trailing = { SettingNavigateIcon(contentDescription = "기기 옮기기 시작 화면으로 이동") },
            )
            SectionHeader(text = "골라서 보낼 때", showDivider = true)
            SettingItemView(
                title = "플레이리스트 보내기",
                icon = Icons.Rounded.LibraryMusic,
                description = "고른 플레이리스트와 그 안의 곡만 보냅니다.",
                onClick = navigateToPlaylistSelect,
                trailing = { SettingNavigateIcon(contentDescription = "플레이리스트 선택 화면으로 이동") },
            )
            SettingItemView(
                title = "곡 보내기",
                icon = Icons.Rounded.MusicNote,
                description = "고른 곡만 보냅니다. 받는 기기가 담을 플레이리스트를 정합니다.",
                onClick = navigateToAudioMediaSelect,
                trailing = { SettingNavigateIcon(contentDescription = "곡 선택 화면으로 이동") },
            )

            if (!uiState.showsSecretNotice) return@Column
            Column(modifier = Modifier.padding(horizontal = screenHorizontalMargin)) {
                SettingNoticeCardView(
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
private fun SettingDataMigrationShareScreenPreview() {
    JellyTubeTheme {
        SettingDataMigrationShareScreen(
            uiState = SettingDataMigrationShareUiState.getMock(),
            navigateToBack = {},
            navigateToSync = {},
            navigateToPlaylistSelect = {},
            navigateToAudioMediaSelect = {},
        )
    }
}
