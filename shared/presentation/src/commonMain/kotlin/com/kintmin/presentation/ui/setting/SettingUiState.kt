package com.kintmin.presentation.ui.setting

data class SettingUiState(
    val isStepEnabled: Boolean = true,
    val shouldInsertAtTopOnDownload: Boolean = false,
    val deviceId: String? = null,
    val backupDescription: String = "",
    val isBackupWarning: Boolean = false,
    val isCheckingAppUpdate: Boolean = false,
)
