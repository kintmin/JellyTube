package com.kintmin.presentation.ui.setting.secret_playlist_guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MobileScreenShare
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.BottomActionBar
import com.kintmin.presentation.designsystem.component.BottomActionButton
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.ui.setting.section.SettingNoticeCardView

@Composable
fun SettingSecretPlaylistGuideScreen(
    navigateToBack: () -> Unit,
    navigateToTryEntry: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = "비밀 플레이리스트",
                onClickBack = navigateToBack,
            )
        },
        bottomBar = {
            BottomActionBar {
                BottomActionButton(
                    text = "플레이리스트 화면에서 해 보기",
                    onClick = navigateToTryEntry,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        modifier = Modifier.size(32.dp),
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "평소에는 보이지 않고,\n비밀모드를 켠 동안에만 보이는 플레이리스트입니다.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "플레이리스트 화면 맨 위의 '플레이리스트' 제목을 길게 누르면 열립니다.",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            SettingNoticeCardView(
                icon = Icons.Rounded.Timer,
                title = "켜 두는 시간",
                text = "켤 때 정한 시간이 지나면 저절로 꺼지고, 비밀 플레이리스트의 재생과 화면도 닫힙니다.",
            )
            SettingNoticeCardView(
                icon = Icons.Rounded.VisibilityOff,
                title = "담으면 달라지는 것",
                text = "담은 곡은 '전체', '미분류', 다른 플레이리스트에서 빠지고 찜도 풀립니다. " +
                    "비밀에서 다시 빼면 미분류로 갑니다.",
            )
            SettingNoticeCardView(
                icon = Icons.Rounded.MobileScreenShare,
                title = "다른 기기로 보낼 때",
                text = "비밀모드를 켠 동안에만 함께 갑니다. 기기를 옮길 때는 켜고 보내세요. " +
                    "받은 기기에서도 비밀모드를 켜야 보입니다.",
            )
            SettingNoticeCardView(
                icon = Icons.Rounded.Info,
                title = "알아 두세요",
                text = "화면에서 숨길 뿐 암호화하지 않습니다. 듣는 동안 잠금화면과 알림에 곡 제목이 보이고, " +
                    "백업 파일에도 들어갑니다.",
            )
            Spacer(Modifier.height(innerPadding.calculateBottomPadding()))
        }
    }
}

@Preview
@Composable
fun SettingSecretPlaylistGuideScreenPreview() {
    JellyTubeTheme {
        SettingSecretPlaylistGuideScreen(navigateToBack = {}, navigateToTryEntry = {})
    }
}
