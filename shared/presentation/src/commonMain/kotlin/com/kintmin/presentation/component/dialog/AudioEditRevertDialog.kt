package com.kintmin.presentation.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.designsystem.theme.JellyTubeTheme

@Composable
fun AudioEditRevertDialog(
    isShow: Boolean,
    onDismiss: () -> Unit,
    onConfirmRevert: () -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = isShow,
        title = "원본으로 되돌리기",
        message = "적용한 편집본과 임시 저장을 포함해 모든 변경사항이 사라지고, 다시 가져올 수 없습니다. " +
            "원본 음원은 그대로 남습니다.",
        confirmText = "되돌리기",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = onConfirmRevert,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun AudioEditRevertDialogPreview() {
    JellyTubeTheme {
        AudioEditRevertDialog(
            isShow = true,
            onDismiss = {},
            onConfirmRevert = {},
        )
    }
}
