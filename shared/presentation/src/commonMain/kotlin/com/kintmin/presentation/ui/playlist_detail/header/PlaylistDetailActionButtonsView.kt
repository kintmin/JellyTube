package com.kintmin.presentation.ui.playlist_detail.header

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeButtonColors
import com.kintmin.presentation.theme.JellyTubeTheme

@Composable
fun PlaylistDetailActionButtonsView(
    modifier: Modifier = Modifier,
    isBasePlaylist: Boolean,
    sendIntent: (PlaylistDetailHeaderIntent) -> Unit,
) {
    // 높이를 고정하면 글꼴 배율을 키웠을 때 글자 상하가 깎인다.
    Row(
        modifier = modifier.heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!isBasePlaylist) {
            OutlinedButton(
                onClick = { sendIntent(PlaylistDetailHeaderIntent.OnClickAdd) },
                contentPadding = CompactButtonPadding,
                colors = JellyTubeButtonColors.secondary(),
            ) {
                Icon(
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(text = "추가", maxLines = 1)
            }
        }
        OutlinedButton(
            onClick = { sendIntent(PlaylistDetailHeaderIntent.OnClickEdit) },
            contentPadding = CompactButtonPadding,
            colors = JellyTubeButtonColors.secondary(),
        ) {
            Icon(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(text = "편집", maxLines = 1)
        }
        Button(
            onClick = { sendIntent(PlaylistDetailHeaderIntent.OnClickPlay) },
            modifier = Modifier.weight(1f),
            contentPadding = CompactButtonPadding,
        ) {
            Icon(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(text = "모두 재생", maxLines = 1)
        }
    }
}

// 가로 화면에서는 재생 토글과 한 줄을 나눠 쓰므로 기본 여백이면 "모두 재생" 이 두 줄로 접힌다.
private val CompactButtonPadding = PaddingValues(start = 12.dp, top = 8.dp, end = 16.dp, bottom = 8.dp)

@Preview
@Composable
fun PlaylistDetailActionButtonsPreview() {
    JellyTubeTheme {
        PlaylistDetailActionButtonsView(isBasePlaylist = false, sendIntent = {})
    }
}
