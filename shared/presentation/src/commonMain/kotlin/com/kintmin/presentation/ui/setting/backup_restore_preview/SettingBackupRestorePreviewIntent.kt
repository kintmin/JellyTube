package com.kintmin.presentation.ui.setting.backup_restore_preview

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface SettingBackupRestorePreviewIntent {
    data object OnClickStartRestore : SettingBackupRestorePreviewIntent

    /** Wi-Fi 가 아닌데도 복원하겠다고 했다. */
    data object OnConfirmCellularRestore : SettingBackupRestorePreviewIntent
    data object OnDismissCellularRestore : SettingBackupRestorePreviewIntent
    data object OnClickStop : SettingBackupRestorePreviewIntent

    /** 멈춘 복원을 이어 받거나, 막고 있던 작업이 끝났는지 다시 본다. */
    data object OnClickRetry : SettingBackupRestorePreviewIntent
    data object OnClickCloseResult : SettingBackupRestorePreviewIntent, ThrottledIntent

    /** 나가기 확인 다이얼로그에서 나가기를 골랐다. */
    data object OnConfirmExit : SettingBackupRestorePreviewIntent, ThrottledIntent
}
