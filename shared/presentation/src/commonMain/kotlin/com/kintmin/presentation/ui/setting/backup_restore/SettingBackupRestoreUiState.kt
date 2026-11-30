package com.kintmin.presentation.ui.setting.backup_restore

data class SettingBackupRestoreUiState(
    val folderLabel: String? = null,
    val backupDescription: String = "",
    val isBackupFailing: Boolean = false,
    val isBackingUp: Boolean = false,
    val unrestorableCount: Int = 0,
    val restoreEntry: RestoreEntry = RestoreEntry.Finding,
    val isFirstLoadDone: Boolean = false,
) {
    companion object {
        fun getMock() = SettingBackupRestoreUiState(
            folderLabel = "Download/JellyTube",
            backupDescription = "마지막 백업 2026년 11월 20일 21시 4분",
            unrestorableCount = 9,
            restoreEntry = RestoreEntry.Multiple(3),
            isFirstLoadDone = true,
        )
    }
}

/** 복원 입구가 어디로 이어지는가. 백업이 하나뿐이면 고르지 않고 바로 미리 본다. */
sealed interface RestoreEntry {
    data object Finding : RestoreEntry
    data object NotFound : RestoreEntry
    data class ReadFailed(val message: String) : RestoreEntry
    data class Single(val backup: BackupFileItem) : RestoreEntry
    data class Multiple(val count: Int) : RestoreEntry
}
