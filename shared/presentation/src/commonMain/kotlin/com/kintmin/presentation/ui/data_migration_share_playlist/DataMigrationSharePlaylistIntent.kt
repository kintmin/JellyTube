package com.kintmin.presentation.ui.data_migration_share_playlist

sealed interface DataMigrationSharePlaylistIntent {

    data class OnClickPlaylistItem(val playlistId: Int) : DataMigrationSharePlaylistIntent

    data object OnClickSelectAll : DataMigrationSharePlaylistIntent

    data object OnClickClearCheckedList : DataMigrationSharePlaylistIntent
}
