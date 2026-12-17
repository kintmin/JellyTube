package com.kintmin.presentation.ui.karaoke_pitch.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.component.dialog.ConfirmStyle
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

@Composable
fun KaraokePitchReanalyzeDialog(
    isShow: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = isShow,
        title = "다시 분석",
        message = "분석이 끝나면 지금 음표가 새 분석 결과로 바뀌고, 음표 편집에서 고친 것도 사라집니다. " +
            "도중에 취소하면 지금 음표가 그대로 남습니다.",
        confirmText = "다시 분석",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun KaraokePitchReanalyzeDialogPreview() {
    JellyTubeTheme {
        KaraokePitchReanalyzeDialog(
            isShow = true,
            onDismiss = {},
            onConfirm = {},
        )
    }
}
