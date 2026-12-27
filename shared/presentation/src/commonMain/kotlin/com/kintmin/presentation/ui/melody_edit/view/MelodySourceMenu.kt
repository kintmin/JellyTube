package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.Column
import com.kintmin.designsystem.theme.JellyTubeTheme

/** 음원을 어디에서 가져올지. */
@Composable
internal fun MelodySourceMenuItems(onClickAppSong: () -> Unit, onClickFile: () -> Unit) {
    DropdownMenuItem(text = { Text("앱의 음원") }, onClick = onClickAppSong)
    DropdownMenuItem(text = { Text("파일") }, onClick = onClickFile)
}

@Preview
@Composable
private fun MelodySourceMenuItemsPreview() {
    JellyTubeTheme {
        Column { MelodySourceMenuItems(onClickAppSong = {}, onClickFile = {}) }
    }
}
