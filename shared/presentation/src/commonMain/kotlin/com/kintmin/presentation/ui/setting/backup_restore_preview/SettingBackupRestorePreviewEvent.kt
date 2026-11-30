package com.kintmin.presentation.ui.setting.backup_restore_preview

sealed interface SettingBackupRestorePreviewEvent {
    data object NavigateToBack : SettingBackupRestorePreviewEvent

    /** 끝난 뒤에는 고르기 화면을 거치지 않고 백업 및 복원 화면으로 돌아간다. */
    data object NavigateToBackupRestore : SettingBackupRestorePreviewEvent
}
