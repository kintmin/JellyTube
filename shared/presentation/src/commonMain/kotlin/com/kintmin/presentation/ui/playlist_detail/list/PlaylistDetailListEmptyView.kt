package com.kintmin.presentation.ui.playlist_detail.list

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.designsystem.theme.JellyTubeTheme

private val EMPTY_HEIGHT = 240.dp

/** 둘을 같은 문구로 두면 검색이 먹지 않은 것과 결과가 없는 것이 구분되지 않는다. */
@Composable
fun PlaylistDetailListEmptyView(
    modifier: Modifier,
    searchText: String,
    isBasePlaylist: Boolean,
    playlistType: PlaylistType?,
    onClickAdd: () -> Unit,
) {
    val isSearching = searchText.isNotEmpty()

    EmptyStateView(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = EMPTY_HEIGHT),
        icon = if (isSearching) Icons.Rounded.SearchOff else Icons.Rounded.LibraryMusic,
        // 검색어가 사용자 입력이라 조사를 붙이면 받침에서 비문이 된다.
        title = if (isSearching) "'$searchText' 와 일치하는 음원이 없습니다" else "담긴 음원이 없습니다",
        description = if (isSearching) "제목의 일부만 적어도 찾습니다" else playlistType.emptyDescription(),
        actionText = if (!isSearching && !isBasePlaylist) "곡 추가하기" else null,
        onClickAction = onClickAdd,
    )
}

/** 곡을 직접 담을 수 없는 곳은 채우는 길이 다른 화면에 있다. 그 자리를 알려 주지 않으면 막다른 길이다. */
private fun PlaylistType?.emptyDescription(): String = when (this) {
    PlaylistType.FAVORITE, PlaylistType.SECRET_FAVORITE -> "재생 화면에서 하트를 누르면 여기에 모입니다"
    PlaylistType.KARAOKE -> "미디어 세부정보에서 TJ 노래방 번호를 연동하면 여기에 모입니다"
    PlaylistType.MELODY -> "음악 만들기에서 곡으로 저장하면 여기에 모입니다"
    else -> "곡을 담아 두면 한 번에 재생할 수 있습니다"
}

@Preview
@Composable
fun PlaylistDetailListEmptyPreview() {
    JellyTubeTheme {
        PlaylistDetailListEmptyView(
            modifier = Modifier,
            searchText = "",
            isBasePlaylist = false,
            playlistType = PlaylistType.USER,
            onClickAdd = {},
        )
    }
}

@Preview
@Composable
fun PlaylistDetailListEmptySearchPreview() {
    JellyTubeTheme {
        PlaylistDetailListEmptyView(
            modifier = Modifier,
            searchText = "찾는 제목",
            isBasePlaylist = false,
            playlistType = PlaylistType.USER,
            onClickAdd = {},
        )
    }
}
