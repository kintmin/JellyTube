package com.kintmin.presentation.ui.setting

import com.kintmin.presentation.mvi.ThrottledIntent


sealed interface SettingIntent {
    data object OnInit : SettingIntent
    data object OnClickShouldInsertAtTopOnDownloadTile : SettingIntent
    data class OnToggleShouldInsertAtTopOnDownload(val value: Boolean) : SettingIntent
    data object OnClickPlaylistIdOnDownloadTile : SettingIntent
    data object OnDismissPlaylistIdOnDownloadBottomSheet : SettingIntent
    data class OnSelectPlaylistIdOnDownload(val playlistId: Int) : SettingIntent
    data object OnClickStepTile : SettingIntent, ThrottledIntent
    data object OnClickBackupRestoreTile : SettingIntent, ThrottledIntent
    data class OnBackupFolderPicked(val folderId: String, val label: String) : SettingIntent
    data object OnClickAnomalyDataCheckTile : SettingIntent, ThrottledIntent
    data object OnClickAppLogTile : SettingIntent, ThrottledIntent
    data object OnClickImportAudioTile : SettingIntent, ThrottledIntent
    data class OnAudioFilesSelected(val uriStrings: List<String>) : SettingIntent
    data class OnSelectImportPlaylist(val playlistId: Int) : SettingIntent
    data object OnDismissImportPlaylistBottomSheet : SettingIntent
    data object OnClickDeviceSaveTile : SettingIntent, ThrottledIntent
    data object OnClickSecretPlaylistGuideTile : SettingIntent, ThrottledIntent
    data object OnClickFileShareReceiveTile : SettingIntent, ThrottledIntent
    data object OnClickDataMigrationSendTile : SettingIntent, ThrottledIntent
    data object OnClickDataMigrationReceiveTile : SettingIntent, ThrottledIntent
    data object OnClickDeviceIdTile : SettingIntent
    data class OnClickVersionTile(val currentVersionName: String) : SettingIntent
    data class OnToggleIsStepEnabled(val value: Boolean) : SettingIntent
    data object OnActivityRecognitionGranted : SettingIntent
    data object OnActivityRecognitionDenied : SettingIntent
}
