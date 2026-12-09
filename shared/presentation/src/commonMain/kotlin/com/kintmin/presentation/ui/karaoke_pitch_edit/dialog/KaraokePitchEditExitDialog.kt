package com.kintmin.presentation.ui.karaoke_pitch_edit.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.ConfirmStyle
import com.kintmin.presentation.ui.common.JellyTubeConfirmDialog

@Composable
fun KaraokePitchEditExitDialog(
    isShow: Boolean,
    onDismiss: () -> Unit,
    onConfirmExit: () -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = isShow,
        title = "음표 편집 나가기",
        message = "저장하지 않은 음표 편집이 사라집니다.",
        dismissText = "계속 편집",
        confirmText = "나가기",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = onConfirmExit,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun KaraokePitchEditExitDialogPreview() {
    JellyTubeTheme {
        KaraokePitchEditExitDialog(
            isShow = true,
            onDismiss = {},
            onConfirmExit = {},
        )
    }
}
