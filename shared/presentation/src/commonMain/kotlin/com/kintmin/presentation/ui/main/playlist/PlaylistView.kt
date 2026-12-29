package com.kintmin.presentation.ui.main.playlist

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.playlist.model.PlaylistViewMode
import com.kintmin.domain.playlist.rule.PlaylistTextLimit
import com.kintmin.presentation.component.artwork.artworkAccentFallback
import com.kintmin.presentation.component.artwork.rememberArtworkAccentColor
import com.kintmin.presentation.component.dialog.PlaylistAddDialog
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.main.playlist.list_item.PlaylistItemView
import com.kintmin.presentation.ui.main.playlist.list_item.PlaylistLibraryBlockView
import com.kintmin.presentation.ui.main.playlist.list_item.PlaylistUserHeaderView

@Composable
fun PlaylistView(
    modifier: Modifier,
    data: List<PlaylistItemUiState>,
    viewMode: PlaylistViewMode,
    nowPlayingPlaylistId: Int?,
    isPlaybackPlaying: Boolean,
    nowPlayingImageFileFullPath: String?,
    sendIntent: (PlaylistIntent) -> Unit,
    secretPlaylistNames: List<String>? = null,
    header: (@Composable () -> Unit)? = null,
    // 가로에서는 제목줄과 재생바가 화면 막대가 아니라 이 뷰의 양쪽 단에 들어온다.
    isSideBySide: Boolean = false,
    sideTitleBar: @Composable () -> Unit = {},
    sidePlayerBar: @Composable () -> Unit = {},
) {
    // 빛은 플레이리스트 표지가 아니라 지금 곡의 앨범아트 색이다. 재생바·곡 목록과 같은 색이 된다.
    val accentColor = rememberArtworkAccentColor(nowPlayingImageFileFullPath) ?: artworkAccentFallback
    val libraryItems = data.filter { it.isBasePlaylist }
    val userItems = data.filterNot { it.isBasePlaylist }
    // 입구가 둘(머리말·빈 상태)이라 다이얼로그는 여기 한 벌만 둔다.
    var showAddDialog by remember { mutableStateOf(false) }

    PlaylistAddDialog(
        showDialog = showAddDialog,
        onDismiss = { showAddDialog = false },
        // 상한을 넘겨 저장된 이름이 있어 양쪽을 같은 상한에 통과시킨다. 그러지 않으면 겹침 경고가 틀린 답을 낸다.
        existingNames = data.map { PlaylistTextLimit.clampTitle(it.name) },
        makePlaylist = { title, type -> sendIntent(PlaylistIntent.MakeNewPlaylist(title, type)) },
        secretNames = secretPlaylistNames?.map(PlaylistTextLimit::clampTitle),
    )


    val onClickAdd = { showAddDialog = true }
    val libraryBlock: @Composable () -> Unit = {
        PlaylistLibraryBlockView(
            modifier = Modifier.fillMaxWidth(),
            data = libraryItems.filterNot { it.isHiddenInLibrary },
            nowPlayingPlaylistId = nowPlayingPlaylistId,
            isPlaying = isPlaybackPlaying,
            accentColor = accentColor,
            sendIntent = sendIntent,
        )
    }
    val userHeader: @Composable () -> Unit = {
        PlaylistUserHeaderView(
            viewMode = viewMode,
            userItemCount = userItems.size,
            sendIntent = sendIntent,
            onClickAdd = onClickAdd,
            // 가로에서는 오른쪽 단 맨 위라 위에 가를 것이 없다.
            showDivider = !isSideBySide,
        )
    }
    val userGridItems: LazyGridScope.() -> Unit = {
        if (userItems.isEmpty()) {
            item(key = "user-empty", span = { GridItemSpan(maxLineSpan) }) {
                PlaylistEmptyView(
                    modifier = Modifier,
                    onClickAdd = onClickAdd,
                )
            }
        } else {
            items(
                count = userItems.size,
                key = { index -> userItems[index].id }
            ) { index ->
                PlaylistItemView(
                    modifier = Modifier,
                    data = userItems[index],
                    viewMode = viewMode,
                    isNowPlaying = userItems[index].id == nowPlayingPlaylistId,
                    isPlaying = isPlaybackPlaying,
                    accentColor = accentColor,
                    sendIntent = sendIntent,
                )
            }
        }
    }

    if (isSideBySide) {
        PlaylistSideBySideView(
            modifier = modifier,
            viewMode = viewMode,
            isLoaded = libraryItems.isNotEmpty(),
            titleBar = sideTitleBar,
            playerBar = sidePlayerBar,
            sideContent = {
                header?.invoke()
                libraryBlock()
            },
            // 머리말의 동작(보기 방식·순서·새로 만들기)은 그것이 바꾸는 격자 위에 둔다.
            gridContent = {
                item(key = "user-header", span = { GridItemSpan(maxLineSpan) }) { userHeader() }
                userGridItems()
            },
        )
        return
    }

    LazyVerticalGrid(
        modifier = modifier,
        columns = GridCells.Fixed(viewMode.columnCount),
        // 좌우 여백을 격자에 주지 않는다. 라이브러리 행의 ink 가 가장자리까지 닿아야 한다.
        // 가장자리 여백은 각 항목이 자기 안쪽 패딩으로 만든다.
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        // 라이브러리가 비어 있다는 것은 아직 안 읽혔다는 뜻이다 — 시스템 플레이리스트 셋은 앱 시작 때
        // 보장되지만 비동기로 들어가 첫 방출에는 없을 수 있다. 그때 항목을 두면 빈 상태가 깜박이고,
        // 머리말에 스크롤이 붙어 뒤이어 위로 끼어드는 라이브러리가 화면 밖으로 밀린다.
        if (libraryItems.isEmpty()) return@LazyVerticalGrid

        if (header != null) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) { header() }
        }

        // 머리말을 붙이지 않는다. 아래 머리말과 구분선이 이미 둘을 가르고,
        // 한 줄을 비워야 전체 항목이 처음 화면에 들어온다.
        item(key = "library-block", span = { GridItemSpan(maxLineSpan) }) { libraryBlock() }

        item(key = "user-header", span = { GridItemSpan(maxLineSpan) }) { userHeader() }

        userGridItems()
    }
}

@Preview
@Composable
fun PlaylistPreview() {
    JellyTubeTheme {
        PlaylistView(
            modifier = Modifier.fillMaxSize(),
            PlaylistItemUiState.getMockList(),
            viewMode = PlaylistViewMode.GRID,
            nowPlayingPlaylistId = 1,
            isPlaybackPlaying = true,
            nowPlayingImageFileFullPath = null,
            sendIntent = {},
        )
    }
}
