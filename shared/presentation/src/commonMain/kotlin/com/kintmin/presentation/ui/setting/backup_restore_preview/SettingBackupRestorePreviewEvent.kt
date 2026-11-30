package com.kintmin.presentation.ui.setting.backup_restore_preview

sealed interface SettingBackupRestorePreviewEvent {
    data object NavigateToBack : SettingBackupRestorePreviewEvent

    data object NavigateToBackupRestore : SettingBackupRestorePreviewEvent
}
