package com.kintmin.presentation.ui.listening_mode.entry

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** [playlistName] 이 있으면 띄운다. */
@Composable
fun ListeningModeSwitchDialog(
    playlistName: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = playlistName != null,
        title = "감상모드",
        // 이름이 사용자 입력이라 조사를 붙이면 받침에서 비문이 된다.
        message = "지금 듣던 플레이리스트를 멈추고 '${playlistName.orEmpty()}' 플레이리스트를 재생합니다.",
        confirmText = "재생",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
fun ListeningModeSwitchDialogPreview() {
    JellyTubeTheme {
        ListeningModeSwitchDialog(
            playlistName = "공부할 때",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
