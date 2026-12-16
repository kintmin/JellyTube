package com.kintmin.presentation.ui.main.playlist.list_item

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.model.PlaylistViewMode
import com.kintmin.presentation.component.artwork.artworkAccentFallback
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.main.playlist.PlaylistIntent
import com.kintmin.presentation.ui.main.playlist.PlaylistItemUiState
import com.kintmin.presentation.ui.main.playlist.dialog.PlaylistDeleteDialog
import com.kintmin.presentation.ui.main.playlist.dialog.SecretPlaylistDeleteDialog

@Composable
fun PlaylistItemView(
    modifier: Modifier,
    data: PlaylistItemUiState,
    viewMode: PlaylistViewMode,
    isNowPlaying: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
    sendIntent: (PlaylistIntent) -> Unit,
) {
    var isShowDialog by remember { mutableStateOf(false) }

    if (data.type == PlaylistType.SECRET) {
        SecretPlaylistDeleteDialog(
            showDialog = isShowDialog,
            onDismiss = { isShowDialog = false },
            playlistName = data.name,
            audioMediaCount = data.audioMediaCount,
            deletePlaylist = { sendIntent(PlaylistIntent.OnClickDeletePlaylist(data)) },
            deletePlaylistWithTracks = { sendIntent(PlaylistIntent.OnClickDeletePlaylistWithTracks(data)) },
        )
    } else {
        PlaylistDeleteDialog(
            showDialog = isShowDialog,
            onDismiss = { isShowDialog = false },
            playlistName = data.name,
            audioMediaCount = data.audioMediaCount,
            deletePlaylist = { sendIntent(PlaylistIntent.OnClickDeletePlaylist(data)) },
        )
    }

    val onClick = { sendIntent(PlaylistIntent.OnClickPlaylistItem(data)) }
    val menu: @Composable (Modifier) -> Unit = { menuModifier ->
        PlaylistItemMenuView(
            modifier = menuModifier,
            data = data,
            onClickDelete = { isShowDialog = true },
            sendIntent = sendIntent,
        )
    }

    when (viewMode) {
        PlaylistViewMode.LIST -> PlaylistRowView(
            modifier = modifier,
            data = data,
            isNowPlaying = isNowPlaying,
            isPlaying = isPlaying,
            accentColor = accentColor,
            onClick = onClick,
            menu = menu,
        )
        PlaylistViewMode.GRID, PlaylistViewMode.COMPACT_GRID -> PlaylistCardView(
            modifier = modifier,
            data = data,
            isNowPlaying = isNowPlaying,
            isPlaying = isPlaying,
            accentColor = accentColor,
            isCompact = viewMode == PlaylistViewMode.COMPACT_GRID,
            onClick = onClick,
            menu = menu,
        )
    }
}

@Preview
@Composable
fun PlaylistItemPreview() {
    JellyTubeTheme {
        PlaylistItemView(
            modifier = Modifier.width(180.dp),
            data = PlaylistItemUiState.getMock().copy(isDownloadTarget = true),
            viewMode = PlaylistViewMode.GRID,
            isNowPlaying = true,
            isPlaying = true,
            accentColor = artworkAccentFallback,
            sendIntent = {},
        )
    }
}
