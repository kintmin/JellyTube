package com.kintmin.presentation.ui.main.playlist.list_item

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** 색을 한 단계 낮춰 같은 머리말에 놓인 만들기가 주, 순서가 보조로 읽히게 한다. */
@Composable
fun PlaylistReorderActionView(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(
            contentColor = JellyTubeTheme.colors.contentSubtle,
            disabledContentColor = JellyTubeTheme.colors.contentDisabled,
        ),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Icon(
            modifier = Modifier.size(18.dp),
            imageVector = Icons.Rounded.SwapVert,
            contentDescription = null,
        )
        Text(
            modifier = Modifier.padding(start = 4.dp),
            text = "순서",
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Preview
@Composable
fun PlaylistReorderActionViewPreview() {
    JellyTubeTheme {
        PlaylistReorderActionView(enabled = true, onClick = {})
    }
}
