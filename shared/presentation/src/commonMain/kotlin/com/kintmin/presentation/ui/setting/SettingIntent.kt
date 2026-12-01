package com.kintmin.presentation.ui.setting


sealed interface SettingIntent {
    data object OnInit : SettingIntent
    data object OnClickShouldInsertAtTopOnDownloadTile : SettingIntent
    data class OnToggleShouldInsertAtTopOnDownload(val value: Boolean) : SettingIntent
    data object OnClickPlaylistIdOnDownloadTile : SettingIntent
    data object OnDismissPlaylistIdOnDownloadBottomSheet : SettingIntent
    data class OnSelectPlaylistIdOnDownload(val playlistId: Int) : SettingIntent
    data object OnClickStepTile : SettingIntent
    data object OnClickBackupRestoreTile : SettingIntent
    data class OnBackupFolderPicked(val folderId: String, val label: String) : SettingIntent
    data object OnClickAnomalyDataCheckTile : SettingIntent
    data object OnClickAppLogTile : SettingIntent
    data object OnClickImportAudioTile : SettingIntent
    data class OnAudioFilesSelected(val uriStrings: List<String>) : SettingIntent
    data class OnSelectImportPlaylist(val playlistId: Int) : SettingIntent
    data object OnDismissImportPlaylistBottomSheet : SettingIntent
    data object OnClickDeviceSaveTile : SettingIntent
    data object OnClickSecretPlaylistGuideTile : SettingIntent
    data object OnClickFileShareReceiveTile : SettingIntent
    data object OnClickDataMigrationSendTile : SettingIntent
    data object OnClickDataMigrationReceiveTile : SettingIntent
    data object OnClickDeviceIdTile : SettingIntent
    data class OnClickVersionTile(val currentVersionName: String) : SettingIntent
    data class OnToggleIsStepEnabled(val value: Boolean) : SettingIntent
    data object OnActivityRecognitionGranted : SettingIntent
    data object OnActivityRecognitionDenied : SettingIntent
}
