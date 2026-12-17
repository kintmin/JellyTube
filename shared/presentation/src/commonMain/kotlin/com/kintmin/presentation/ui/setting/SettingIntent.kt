package com.kintmin.presentation.ui.setting

import com.kintmin.presentation.mvi.ThrottledIntent


sealed interface SettingIntent {
    data object OnInit : SettingIntent
    data object OnClickStepTile : SettingIntent, ThrottledIntent
    data object OnClickBackupRestoreTile : SettingIntent, ThrottledIntent
    data class OnBackupFolderPicked(val folderId: String, val label: String) : SettingIntent
    data object OnClickAnomalyDataCheckTile : SettingIntent, ThrottledIntent
    data object OnClickAppLogTile : SettingIntent, ThrottledIntent
    data object OnClickOssLicensesTile : SettingIntent, ThrottledIntent
    data object OnClickSecretPlaylistGuideTile : SettingIntent, ThrottledIntent
    data object OnClickDeviceIdTile : SettingIntent
    data class OnClickVersionTile(val currentVersionName: String) : SettingIntent
    data class OnToggleIsStepEnabled(val value: Boolean) : SettingIntent
    data class OnToggleInsertAtTopOnDownload(val value: Boolean) : SettingIntent
    data object OnActivityRecognitionGranted : SettingIntent
    data object OnActivityRecognitionDenied : SettingIntent
}
