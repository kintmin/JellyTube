package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

@Composable
internal fun ListenButton(
    isSounding: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = "듣기",
) {
    FilledIconButton(modifier = modifier.size(56.dp), onClick = onClick) {
        Icon(
            imageVector = if (isSounding) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            contentDescription = if (isSounding) "멈추기" else description,
        )
    }
}

@Preview
@Composable
private fun ListenButtonPreview() {
    JellyTubeTheme {
        Row {
            ListenButton(isSounding = false, onClick = {})
            ListenButton(isSounding = true, onClick = {})
        }
    }
}
