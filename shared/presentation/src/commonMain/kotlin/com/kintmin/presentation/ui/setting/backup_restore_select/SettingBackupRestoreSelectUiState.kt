package com.kintmin.presentation.ui.setting.backup_restore_select

import com.kintmin.presentation.ui.setting.backup_restore.BackupFileItem

sealed interface SettingBackupRestoreSelectUiState {
    data object Finding : SettingBackupRestoreSelectUiState
    data class Failed(val message: String) : SettingBackupRestoreSelectUiState

    /** 최근 것부터. */
    data class Loaded(val backups: List<BackupFileItem>) : SettingBackupRestoreSelectUiState

    companion object {
        fun getMock() = Loaded(
            listOf(
                BackupFileItem("JellyTube_20261201_9f1c2d3e-4b5a-4c6d-8e7f-0a1b2c3d4e5f.json.gz", "2026년 12월 1일 백업"),
                BackupFileItem("JellyTube_20261118_1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d.json.gz", "2026년 11월 18일 백업"),
                BackupFileItem("jellytube-backup.json.gz", "이전 버전의 백업"),
            ),
        )
    }
}
