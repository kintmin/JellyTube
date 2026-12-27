package com.kintmin.presentation.ui.setting

import com.kintmin.domain.app_update.model.AppRelease

sealed interface SettingEvent {
    data object NavigateToStepScreen : SettingEvent
    data object NavigateToAppLogScreen : SettingEvent
    data object NavigateToOssLicensesScreen : SettingEvent
    data object NavigateToBackupRestoreScreen : SettingEvent
    data object LaunchBackupFolderPicker : SettingEvent
    data object NavigateToSecretPlaylistGuideScreen : SettingEvent
    data object RequestActivityRecognitionPermission : SettingEvent
    data class ShowToast(val message: String) : SettingEvent
    data class CopyDeviceId(val deviceId: String) : SettingEvent
    data class ShowAppUpdateDialog(val release: AppRelease) : SettingEvent
    data object ShowAlreadyLatest : SettingEvent
    data class OpenStoreForUpdate(val storePageUrl: String) : SettingEvent
    data object ShowAppUpdateCheckFailed : SettingEvent
}
