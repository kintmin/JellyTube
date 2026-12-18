package com.kintmin.presentation.ui.main.youtube_search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.platform.textClipEntry
import kotlinx.coroutines.launch

/** 지금 보고 있는 페이지 주소. 누르면 복사한다. */
@Composable
fun YoutubeCurrentUrlBar(
    url: String,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val toaster = rememberToaster()
    val scope = rememberCoroutineScope()

    Row(
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClickLabel = "지금 페이지 주소 복사", role = Role.Button) {
                scope.launch {
                    clipboard.setClipEntry(textClipEntry(url))
                    toaster.show("주소를 복사했습니다.")
                }
            }
            .padding(start = 16.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = url,
            style = MaterialTheme.typography.bodySmall,
            color = JellyTubeTheme.colors.contentMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            modifier = Modifier.size(18.dp),
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = null,
            tint = JellyTubeTheme.colors.contentMuted,
        )
    }
}

@Preview
@Composable
private fun YoutubeCurrentUrlBarPreview() {
    JellyTubeTheme {
        YoutubeCurrentUrlBar(url = "https://m.youtube.com/watch?v=dQw4w9WgXcQ&list=PLabcdefghijklmnop")
    }
}
