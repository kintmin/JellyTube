package com.kintmin.presentation.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.component.dialog.ConfirmStyle
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** 꾸민 썸네일을 다른 그림으로 바꾸면 꾸민 기록이 사라진다. 복구할 수 없어 Destructive 다. */
@Composable
fun DiscardEditedThumbnailDialog(
    showDialog: Boolean,
    result: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = showDialog,
        title = "꾸민 썸네일 버리기",
        message = "꾸며 둔 기록(올린 그림·펜·바탕색)이 사라져 다시 이어서 고칠 수 없습니다.\n$result",
        confirmText = confirmText,
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun DiscardEditedThumbnailDialogPreview() {
    JellyTubeTheme {
        DiscardEditedThumbnailDialog(
            showDialog = true,
            result = "받아온 기본 썸네일로 돌아갑니다.",
            confirmText = "버리고 되돌리기",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
