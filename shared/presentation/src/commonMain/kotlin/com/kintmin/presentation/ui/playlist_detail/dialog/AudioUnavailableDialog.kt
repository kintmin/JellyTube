package com.kintmin.presentation.ui.playlist_detail.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** [mediaName] 이 null 이면 닫혀 있다. */
@Composable
fun AudioUnavailableDialog(
    mediaName: String?,
    onClickDetail: () -> Unit,
    onDismiss: () -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = mediaName != null,
        title = "원본을 찾을 수 없습니다",
        message = "'${mediaName.orEmpty()}' 의 기기 파일이 지워졌거나 옮겨졌습니다. 파일이 든 폴더를 다시 등록하면 이어집니다.",
        dismissText = "닫기",
        confirmText = "곡 정보",
        onConfirm = onClickDetail,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun AudioUnavailableDialogPreview() {
    JellyTubeTheme {
        AudioUnavailableDialog(mediaName = "밤편지", onClickDetail = {}, onDismiss = {})
    }
}
