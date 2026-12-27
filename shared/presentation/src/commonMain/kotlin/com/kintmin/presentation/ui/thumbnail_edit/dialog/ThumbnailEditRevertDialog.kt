package com.kintmin.presentation.ui.thumbnail_edit.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog

@Composable
fun ThumbnailEditRevertDialog(
    isShow: Boolean,
    isPlaylist: Boolean,
    onDismiss: () -> Unit,
    onConfirmRevert: () -> Unit,
) {
    val original = if (isPlaylist) "첫 곡의 썸네일" else "기본 썸네일"
    JellyTubeConfirmDialog(
        showDialog = isShow,
        title = "원본으로 되돌리기",
        message = "적용한 썸네일과 임시 저장, 직접 고른 사진을 포함해 모든 변경사항이 사라지고, 다시 가져올 수 없습니다. " +
            "썸네일은 ${original}로 돌아갑니다.",
        confirmText = "되돌리기",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = onConfirmRevert,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun ThumbnailEditRevertDialogPreview() {
    JellyTubeTheme {
        ThumbnailEditRevertDialog(isShow = true, isPlaylist = false, onDismiss = {}, onConfirmRevert = {})
    }
}
