package com.kintmin.presentation.ui.my_music_audio_list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.listen_history.model.ListenedAudioMediaKind
import com.kintmin.presentation.component.artwork.AudioArtwork
import com.kintmin.presentation.designsystem.component.list.EmptyStateView
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.ui.main.my_music.title
import kotlinx.datetime.number
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MyMusicAudioListScreen(
    navigateToBack: () -> Unit,
    navigateToAudioMediaDetail: (audioMediaId: Int) -> Unit,
) {
    val viewModel = koinViewModel<MyMusicAudioListViewModel>()
    val uiState by viewModel.uiState.collectAsState()

    MyMusicAudioListScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        navigateToAudioMediaDetail = navigateToAudioMediaDetail,
    )
}

@Composable
fun MyMusicAudioListScreen(
    uiState: MyMusicAudioListUiState,
    navigateToBack: () -> Unit,
    navigateToAudioMediaDetail: (audioMediaId: Int) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = uiState.kind.title, onClickBack = navigateToBack) },
    ) { innerPadding ->
        if (!uiState.isLoading && uiState.items.isEmpty()) {
            EmptyStateView(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                icon = Icons.Rounded.LibraryMusic,
                title = "해당하는 곡이 없습니다",
            )
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            items(uiState.items, key = { it.audioMediaId }) { item ->
                MyMusicAudioItemView(
                    item = item,
                    kind = uiState.kind,
                    onClick = { navigateToAudioMediaDetail(item.audioMediaId) },
                )
            }
        }
    }
}

@Composable
private fun MyMusicAudioItemView(
    item: MyMusicAudioItemUiState,
    kind: ListenedAudioMediaKind,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClickLabel = "곡 정보 보기", role = Role.Button, onClick = onClick)
            .padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AudioArtwork(
            modifier = Modifier.size(48.dp).clip(MaterialTheme.shapes.small),
            imageFileFullPath = item.imageFileFullPath,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = item.metaText(kind)
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JellyTubeTheme.colors.contentMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 목록마다 그 목록에 든 까닭을 보인다 — 인기곡은 횟수, 한동안 듣지 않은 곡은 마지막으로 들은 날. */
private fun MyMusicAudioItemUiState.metaText(kind: ListenedAudioMediaKind): String {
    val reason = when (kind) {
        ListenedAudioMediaKind.TOP -> "${playCount}회"
        ListenedAudioMediaKind.STALE ->
            lastListenedDate?.let { "${it.year}년 ${it.month.number}월 ${it.day}일에 마지막으로 들음" }
        ListenedAudioMediaKind.UNHEARD -> null
    }
    return listOfNotNull(artist.takeIf { it.isNotBlank() }, reason).joinToString(" · ")
}

@Preview
@Composable
private fun MyMusicAudioListScreenPreview() {
    JellyTubeTheme {
        MyMusicAudioListScreen(
            uiState = MyMusicAudioListUiState.getMock(),
            navigateToBack = {},
            navigateToAudioMediaDetail = {},
        )
    }
}

@Preview
@Composable
private fun MyMusicAudioListScreenStalePreview() {
    JellyTubeTheme {
        MyMusicAudioListScreen(
            uiState = MyMusicAudioListUiState.getMock(ListenedAudioMediaKind.STALE),
            navigateToBack = {},
            navigateToAudioMediaDetail = {},
        )
    }
}

@Preview
@Composable
private fun MyMusicAudioListScreenEmptyPreview() {
    JellyTubeTheme {
        MyMusicAudioListScreen(
            uiState = MyMusicAudioListUiState(kind = ListenedAudioMediaKind.UNHEARD, isLoading = false),
            navigateToBack = {},
            navigateToAudioMediaDetail = {},
        )
    }
}

@Preview
@Composable
private fun MyMusicAudioItemViewPreview() {
    JellyTubeTheme {
        MyMusicAudioItemView(
            item = MyMusicAudioListUiState.getMock().items.first(),
            kind = ListenedAudioMediaKind.TOP,
            onClick = {},
        )
    }
}
