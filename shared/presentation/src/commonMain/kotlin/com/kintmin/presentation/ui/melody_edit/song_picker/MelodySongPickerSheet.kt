package com.kintmin.presentation.ui.melody_edit.song_picker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.component.artwork.AudioArtwork
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.presentation.component.core.keepScrollInsideSheet
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.component.core.text_field.SearchField
import com.kintmin.presentation.component.core.text_field.floatingField
import org.koin.compose.viewmodel.koinViewModel

/** 레이어에 얹을 앱의 곡을 하나 고른다. */
@Composable
internal fun MelodySongPickerSheet(onSelect: (audioMediaId: Int) -> Unit, onDismiss: () -> Unit) {
    val viewModel = koinViewModel<MelodySongPickerViewModel>()
    val data by viewModel.uiState.collectAsState()
    // 다시 열었을 때 지난 검색어가 남아 있으면 곡이 사라진 것처럼 보인다.
    DisposableEffect(Unit) { onDispose { viewModel.changeSearchText("") } }
    JellyTubeBottomSheet(onDismissRequest = onDismiss) {
        MelodySongPickerView(data = data, onSearch = viewModel::changeSearchText, onSelect = onSelect)
    }
}

@Composable
private fun MelodySongPickerView(
    data: MelodySongPickerUiState,
    onSearch: (String) -> Unit,
    onSelect: (audioMediaId: Int) -> Unit,
) {
    // 흐름을 거쳐 돌아온 값을 칸에 넣으면 한글 조합이 끊긴다.
    var searchText by remember { mutableStateOf(data.searchText) }
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin),
            text = "얹을 곡 고르기",
            style = MaterialTheme.typography.titleLarge,
        )
        SearchField(
            modifier = Modifier.fillMaxWidth().padding(horizontal = screenHorizontalMargin, vertical = 12.dp).floatingField(),
            value = searchText,
            placeholder = "곡 제목 검색",
            onValueChange = {
                searchText = it
                onSearch(it)
            },
        )
        if (data.songList?.isEmpty() == true) {
            val isSearching = data.searchText.isNotEmpty()
            EmptyStateView(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                icon = if (isSearching) Icons.Rounded.SearchOff else Icons.Rounded.LibraryMusic,
                title = if (isSearching) "검색어와 일치하는 곡이 없습니다" else "얹을 수 있는 곡이 없습니다",
                description = null,
            )
        }
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth().keepScrollInsideSheet()) {
            items(items = data.songList.orEmpty(), key = { it.id }) { song -> SongRow(song = song, onClick = { onSelect(song.id) }) }
        }
    }
}

@Composable
private fun SongRow(song: MelodySongPickerUiState.Song, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = screenHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AudioArtwork(
            imageFileFullPath = song.imageFileFullPath,
            modifier = Modifier.size(48.dp).clip(MaterialTheme.shapes.small).background(JellyTubeTheme.colors.subtleFill),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = song.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (song.artist.isNotBlank()) {
                Text(text = song.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(text = song.playTime, style = MaterialTheme.typography.bodySmall)
    }
}

@Preview
@Composable
private fun MelodySongPickerViewPreview() {
    JellyTubeTheme {
        MelodySongPickerView(
            data = MelodySongPickerUiState(
                songList = listOf(
                    MelodySongPickerUiState.Song(1, "비 오는 날 흥얼거림", "", "00:42", null),
                    MelodySongPickerUiState.Song(2, "밤편지", "아이유", "04:13", null),
                ),
            ),
            onSearch = {},
            onSelect = {},
        )
    }
}
