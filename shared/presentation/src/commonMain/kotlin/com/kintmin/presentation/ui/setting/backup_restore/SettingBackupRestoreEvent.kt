package com.kintmin.presentation.ui.setting.backup_restore

sealed interface SettingBackupRestoreEvent {
    data object LaunchBackupFolderPicker : SettingBackupRestoreEvent
    data class ShowToast(val message: String) : SettingBackupRestoreEvent
    data object NavigateToRestoreSelect : SettingBackupRestoreEvent
    data class NavigateToRestorePreview(val fileName: String) : SettingBackupRestoreEvent
}
