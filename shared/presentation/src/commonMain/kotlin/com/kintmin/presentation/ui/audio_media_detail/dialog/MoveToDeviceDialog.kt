package com.kintmin.presentation.ui.audio_media_detail.dialog

import com.kintmin.domain.edition.rule.EditionFeatures
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

@Composable
fun MoveToDeviceDialog(
    isShow: Boolean,
    onDismiss: () -> Unit,
    onConfirmMove: () -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = isShow,
        title = "기기로 옮기기",
        message = "원본 음원을 기기의 Music/${EditionFeatures.APP_NAME} 폴더로 옮기고 앱의 사본을 지웁니다. 다른 음악 앱에서도 보이고, 편집본은 앱에 남습니다.",
        confirmText = "옮기기",
        onConfirm = onConfirmMove,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun MoveToDeviceDialogPreview() {
    JellyTubeTheme {
        MoveToDeviceDialog(isShow = true, onDismiss = {}, onConfirmMove = {})
    }
}
