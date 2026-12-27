package com.kintmin.presentation.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.platform.device.AppPermission
import com.kintmin.presentation.platform.device.SystemSettingsTarget
import com.kintmin.presentation.platform.device.rememberPermissionController
import com.kintmin.presentation.platform.device.rememberSystemSettingsOpener
import com.kintmin.presentation.platform.rememberToaster

/** 저장소 권한을 먼저 확인하고 [onSave] 를 부르는 동작을 돌려준다. OS 버전별로 권한이 필요한지는 구현이 판단한다. */
@Composable
fun rememberSaveWithStoragePermission(onSave: () -> Unit): () -> Unit {
    val toaster = rememberToaster()
    val permissionController = rememberPermissionController()
    val systemSettingsOpener = rememberSystemSettingsOpener()
    var hasRequested by remember { mutableStateOf(false) }
    var isDialogVisible by remember { mutableStateOf(false) }

    StoragePermissionDialog(
        isShow = isDialogVisible,
        onOpenSettings = {
            isDialogVisible = false
            if (!systemSettingsOpener.open(SystemSettingsTarget.AppPermissions)) {
                toaster.show("설정을 열 수 없습니다. 직접 설정 앱에서 허용해주세요.")
            }
        },
        onDismiss = { isDialogVisible = false },
    )

    return {
        if (permissionController.isGranted(AppPermission.MediaStorage)) {
            onSave()
        } else if (hasRequested) {
            isDialogVisible = true
        } else {
            hasRequested = true
            permissionController.request(listOf(AppPermission.MediaStorage)) { result ->
                if (result[AppPermission.MediaStorage] == true) {
                    onSave()
                } else {
                    toaster.show("저장 권한이 없어 기기에 저장할 수 없습니다.")
                }
            }
        }
    }
}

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
