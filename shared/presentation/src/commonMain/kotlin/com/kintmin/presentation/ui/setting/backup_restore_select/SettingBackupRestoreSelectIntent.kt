package com.kintmin.presentation.ui.setting.backup_restore_select

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface SettingBackupRestoreSelectIntent {
    /** 고른 백업이 그새 지워졌으면 미리보기에서 돌아올 때 새 목록이어야 한다. */
    data object OnResume : SettingBackupRestoreSelectIntent
    data class OnClickBackup(val fileName: String) : SettingBackupRestoreSelectIntent, ThrottledIntent
}
