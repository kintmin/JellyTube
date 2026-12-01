package com.kintmin.presentation.ui.setting.backup_restore_select

sealed interface SettingBackupRestoreSelectEvent {
    data class NavigateToRestorePreview(val fileName: String) : SettingBackupRestoreSelectEvent
}
