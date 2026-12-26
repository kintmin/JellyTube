package com.kintmin.presentation.ui.audio_add

sealed interface AudioAddEvent {
    data object LaunchAudioFilePicker : AudioAddEvent
    data object LaunchAudioFolderPicker : AudioAddEvent
    data object RequestDeviceAudioPermission : AudioAddEvent
    data object NavigateToFileShareReceive : AudioAddEvent
    data object NavigateToDataMigrationReceive : AudioAddEvent
    data object NavigateToDataMigrationSend : AudioAddEvent
    data object NavigateToDeviceSave : AudioAddEvent
    data class NavigateToChordStudio(val startsFromTheme: Boolean) : AudioAddEvent
    data object NavigateToEarTraining : AudioAddEvent
    data class NavigateToPlaylistTrack(
        val playlistId: Int,
        val audioMediaId: Int,
        val isBasePlaylist: Boolean,
    ) : AudioAddEvent
    data class NavigateToLyricsEdit(val audioMediaId: Int) : AudioAddEvent
    data class NavigateToAudioEdit(val audioMediaId: Int) : AudioAddEvent
    data class NavigateToThumbnailEdit(val audioMediaId: Int) : AudioAddEvent
    data class ShowToast(val message: String) : AudioAddEvent
}
