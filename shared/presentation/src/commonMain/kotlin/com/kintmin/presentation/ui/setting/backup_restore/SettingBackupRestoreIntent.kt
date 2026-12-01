package com.kintmin.presentation.ui.setting.backup_restore

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface SettingBackupRestoreIntent {
    /** 복원하고 돌아오면 백업 수와 되돌릴 수 없는 곡 수가 바뀌어 있을 수 있다. */
    data object OnResume : SettingBackupRestoreIntent
    data object OnClickBackupNow : SettingBackupRestoreIntent

    /** 폴더를 바꾸거나, 재설치 뒤 백업이 있는 폴더를 다시 고른다. */
    data object OnClickPickFolder : SettingBackupRestoreIntent, ThrottledIntent
    data class OnBackupFolderPicked(val folderId: String, val label: String) : SettingBackupRestoreIntent
    data object OnClickRestore : SettingBackupRestoreIntent, ThrottledIntent
}
