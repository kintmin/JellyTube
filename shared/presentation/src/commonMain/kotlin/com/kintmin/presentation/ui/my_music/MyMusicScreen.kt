package com.kintmin.presentation.ui.my_music

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.listen_history.model.ListenedAudioMediaKind
import com.kintmin.domain.listen_history.rule.ListeningDigest
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.extension.toListenedText
import com.kintmin.presentation.component.core.list.ActionRow
import com.kintmin.presentation.component.core.list.ActionRowNavigateIcon
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MyMusicScreen(
    navigateToBack: () -> Unit,
    navigateToAudioMediaList: (ListenedAudioMediaKind) -> Unit,
    navigateToYearInListening: () -> Unit,
) {
    val viewModel = koinViewModel<MyMusicViewModel>()
    val uiState by viewModel.uiState.collectAsState()

    MyMusicScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        navigateToAudioMediaList = navigateToAudioMediaList,
        navigateToYearInListening = navigateToYearInListening,
    )
}

@Composable
fun MyMusicScreen(
    uiState: MyMusicUiState,
    navigateToBack: () -> Unit,
    navigateToAudioMediaList: (ListenedAudioMediaKind) -> Unit,
    navigateToYearInListening: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "나의 음악", onClickBack = navigateToBack) },
    ) { innerPadding ->
        if (!uiState.isLoading) {
            MyMusicContent(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(innerPadding),
                uiState = uiState,
                navigateToAudioMediaList = navigateToAudioMediaList,
                navigateToYearInListening = navigateToYearInListening,
            )
        }
    }
}

@Composable
private fun MyMusicContent(
    uiState: MyMusicUiState,
    navigateToAudioMediaList: (ListenedAudioMediaKind) -> Unit,
    navigateToYearInListening: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (uiState.hasNoRecord) {
            EmptyStateView(
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                icon = Icons.Rounded.Equalizer,
                title = "아직 들은 기록이 없습니다",
                description = "한 곡을 30초 넘게 들으면 여기에 쌓입니다",
            )
        } else {
            MonthSummaryCard(
                modifier = Modifier.padding(horizontal = screenHorizontalMargin, vertical = 16.dp),
                listenedText = uiState.monthListened.toListenedText(),
                audioMediaCount = uiState.monthAudioMediaCount,
            )
        }

        SectionHeader(text = "다시 만나보세요")
        ListenedAudioMediaKind.entries.forEach { kind ->
            val count = uiState.countOf(kind)
            ActionRow(
                title = kind.title,
                description = when {
                    count == 0 -> kind.emptyText
                    // 인기곡은 상한에서 자른 목록이다. 꽉 찼으면 곡 수가 아니라 순위표라고 알린다.
                    kind == ListenedAudioMediaKind.TOP && count >= ListeningDigest.TOP_AUDIO_MEDIA_LIMIT ->
                        "TOP ${ListeningDigest.TOP_AUDIO_MEDIA_LIMIT}"
                    else -> "${count}곡"
                },
                // 볼 곡이 없으면 들어가도 빈 화면이다.
                onClick = if (count == 0) null else ({ navigateToAudioMediaList(kind) }),
                enabled = count != 0,
                trailing = if (count == 0) null else ({ ActionRowNavigateIcon(contentDescription = null) }),
            )
        }

        if (!uiState.hasNoRecord) {
            SectionHeader(text = "시간대별 취향", showDivider = true)
            DayPartFavoriteList(favorites = uiState.dayPartFavorites)

            SectionHeader(text = "돌아보기", showDivider = true)
            ActionRow(
                title = "연간 결산",
                description = "한 해의 감상 시간과 많이 들은 곡",
                onClick = navigateToYearInListening,
                trailing = { ActionRowNavigateIcon(contentDescription = null) },
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

val ListenedAudioMediaKind.title: String
    get() = when (this) {
        ListenedAudioMediaKind.TOP -> "나의 인기곡"
        ListenedAudioMediaKind.STALE -> "한동안 듣지 않은 곡"
        ListenedAudioMediaKind.UNHEARD -> "아직 발견하지 못한 곡"
    }

internal val ListenedAudioMediaKind.emptyText: String
    get() = when (this) {
        ListenedAudioMediaKind.TOP -> "최근 ${ListeningDigest.RECENT_DAYS}일 동안 들은 곡이 없습니다"
        ListenedAudioMediaKind.STALE -> "한동안 듣지 않은 곡이 없습니다"
        ListenedAudioMediaKind.UNHEARD -> "아직 듣지 않은 곡이 없습니다"
    }

@Preview
@Composable
private fun MyMusicScreenPreview() {
    JellyTubeTheme {
        MyMusicScreen(
            uiState = MyMusicUiState.getMock(),
            navigateToBack = {},
            navigateToAudioMediaList = {},
            navigateToYearInListening = {},
        )
    }
}

@Preview
@Composable
private fun MyMusicScreenEmptyPreview() {
    JellyTubeTheme {
        MyMusicScreen(
            uiState = MyMusicUiState(
                isLoading = false,
                audioMediaCountByKind = mapOf(ListenedAudioMediaKind.UNHEARD to 12),
            ),
            navigateToBack = {},
            navigateToAudioMediaList = {},
            navigateToYearInListening = {},
        )
    }
}
