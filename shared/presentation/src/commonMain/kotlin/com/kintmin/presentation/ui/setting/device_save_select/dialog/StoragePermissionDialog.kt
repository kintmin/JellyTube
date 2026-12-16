package com.kintmin.presentation.ui.setting.device_save_select.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** "다시 묻지 않음" 으로 거부되면 OS 가 권한 창을 띄우지 않아 설정으로 보내는 것이 유일한 길이다. */
@Composable
fun StoragePermissionDialog(
    isShow: Boolean,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = isShow,
        title = "기기에 저장하려면 권한이 필요합니다",
        message = "설정에서 저장공간 권한을 허용해주세요.",
        dismissText = "나중에",
        confirmText = "설정 열기",
        onConfirm = onOpenSettings,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun StoragePermissionDialogPreview() {
    JellyTubeTheme {
        StoragePermissionDialog(isShow = true, onOpenSettings = {}, onDismiss = {})
    }
}
