package com.kintmin.presentation.ui.karaoke_pitch.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.component.dialog.ConfirmStyle
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

@Composable
fun KaraokePitchAnalysisExitDialog(
    isShow: Boolean,
    onDismiss: () -> Unit,
    onConfirmExit: () -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = isShow,
        title = "분석 중에 나가기",
        message = "나가면 분석이 멈추고, 다음에 분석하면 처음부터 다시 합니다.",
        dismissText = "계속 분석",
        confirmText = "나가기",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = onConfirmExit,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun KaraokePitchAnalysisExitDialogPreview() {
    JellyTubeTheme {
        KaraokePitchAnalysisExitDialog(
            isShow = true,
            onDismiss = {},
            onConfirmExit = {},
        )
    }
}
