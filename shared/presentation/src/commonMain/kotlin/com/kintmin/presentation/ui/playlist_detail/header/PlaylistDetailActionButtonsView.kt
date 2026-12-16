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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

@Composable
fun PlaylistDetailActionButtonsView(
    modifier: Modifier = Modifier,
    isBasePlaylist: Boolean,
    sendIntent: (PlaylistDetailHeaderIntent) -> Unit,
    /** 재생 토글과 한 줄을 나눠 쓰는 가로 조작 줄. 기본 여백이면 "모두 재생" 이 두 줄로 접힌다. */
    isCompact: Boolean = false,
) {
    val contentPadding = if (isCompact) CompactButtonPadding else ButtonDefaults.ButtonWithIconContentPadding
    // 세로는 큰 글꼴에서 줄을 바꿔 다 보이게 둔다.
    val maxLines = if (isCompact) 1 else Int.MAX_VALUE
    // 높이를 고정하면 글꼴 배율을 키웠을 때 글자 상하가 깎인다.
    Row(
        modifier = modifier.heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!isBasePlaylist) {
            OutlinedButton(
                onClick = { sendIntent(PlaylistDetailHeaderIntent.OnClickAdd) },
                contentPadding = contentPadding,
                colors = JellyTubeButtonColors.secondary(),
            ) {
                Icon(
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(text = "추가", maxLines = maxLines, overflow = TextOverflow.Ellipsis)
            }
        }
        OutlinedButton(
            onClick = { sendIntent(PlaylistDetailHeaderIntent.OnClickEdit) },
            contentPadding = contentPadding,
            colors = JellyTubeButtonColors.secondary(),
        ) {
            Icon(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(text = "편집", maxLines = maxLines, overflow = TextOverflow.Ellipsis)
        }
        Button(
            onClick = { sendIntent(PlaylistDetailHeaderIntent.OnClickPlay) },
            modifier = Modifier.weight(1f),
            contentPadding = contentPadding,
        ) {
            Icon(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
            Text(text = "모두 재생", maxLines = maxLines, overflow = TextOverflow.Ellipsis)
        }
    }
}

private val CompactButtonPadding = PaddingValues(start = 12.dp, top = 8.dp, end = 16.dp, bottom = 8.dp)

@Preview
@Composable
fun PlaylistDetailActionButtonsPreview() {
    JellyTubeTheme {
        PlaylistDetailActionButtonsView(isBasePlaylist = false, sendIntent = {})
    }
}
