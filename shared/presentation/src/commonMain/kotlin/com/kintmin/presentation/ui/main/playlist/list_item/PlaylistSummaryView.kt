package com.kintmin.presentation.ui.main.playlist.list_item

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.main.playlist.PlaylistItemUiState

@Composable
fun PlaylistSummaryView(
    modifier: Modifier,
    data: PlaylistItemUiState,
    fontSize: TextUnit = TextUnit.Unspecified,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (data.isDownloadTarget) {
            Icon(
                modifier = Modifier
                    .padding(end = 2.dp)
                    .size(14.dp),
                imageVector = Icons.Rounded.Download,
                contentDescription = "기본 다운로드 플레이리스트",
                tint = JellyTubeTheme.colors.contentMuted,
            )
        }
        Text(
            text = data.summaryString,
            style = MaterialTheme.typography.bodySmall,
            fontSize = fontSize,
            color = JellyTubeTheme.colors.contentMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview
@Composable
fun PlaylistSummaryPreview() {
    JellyTubeTheme {
        PlaylistSummaryView(
            modifier = Modifier,
            data = PlaylistItemUiState.getMock().copy(isDownloadTarget = true),
        )
    }
}
