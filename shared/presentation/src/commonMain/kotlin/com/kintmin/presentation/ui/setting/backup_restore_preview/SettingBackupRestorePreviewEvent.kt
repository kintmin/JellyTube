package com.kintmin.presentation.ui.setting.backup_restore_preview

sealed interface SettingBackupRestorePreviewEvent {
    data object NavigateToBack : SettingBackupRestorePreviewEvent

    data object NavigateToBackupRestore : SettingBackupRestorePreviewEvent

    /** 다시 설치하면 음원 읽기 권한도 사라진다. 없으면 기기 파일에 잇지 못한다. */
    data object RequestDeviceAudioPermission : SettingBackupRestorePreviewEvent
}
