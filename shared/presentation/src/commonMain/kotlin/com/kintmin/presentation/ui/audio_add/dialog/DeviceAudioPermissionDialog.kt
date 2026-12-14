package com.kintmin.presentation.ui.audio_add.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.JellyTubeConfirmDialog

/** "다시 묻지 않음" 으로 거부되면 OS 가 권한 창을 띄우지 않아 설정으로 보내는 것이 유일한 길이다. */
@Composable
fun DeviceAudioPermissionDialog(
    isShow: Boolean,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    JellyTubeConfirmDialog(
        showDialog = isShow,
        title = "폴더를 등록하려면 권한이 필요합니다",
        message = "설정에서 음악 및 오디오 권한을 허용해주세요. 권한 없이 파일 선택으로 가져온 곡은 앱에 한 벌 더 저장됩니다.",
        dismissText = "나중에",
        confirmText = "설정 열기",
        onConfirm = onOpenSettings,
        onDismiss = onDismiss,
    )
}

@Preview
@Composable
private fun DeviceAudioPermissionDialogPreview() {
    JellyTubeTheme {
        DeviceAudioPermissionDialog(isShow = true, onOpenSettings = {}, onDismiss = {})
    }
}
