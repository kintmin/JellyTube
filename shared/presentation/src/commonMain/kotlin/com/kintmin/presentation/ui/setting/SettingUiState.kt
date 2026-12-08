package com.kintmin.presentation.ui.setting

data class SettingUiState(
    val isStepEnabled: Boolean = true,
    val deviceId: String? = null,
    val backupDescription: String = "",
    val isBackupWarning: Boolean = false,
    val isCheckingAppUpdate: Boolean = false,
)
