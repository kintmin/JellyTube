package com.kintmin.presentation.ui.data_migration_share_playlist

sealed interface DataMigrationSharePlaylistIntent {

    data class OnClickPlaylistItem(val playlistId: Int) : DataMigrationSharePlaylistIntent

    data class OnDragSelectItems(val checkedIds: Set<Int>) : DataMigrationSharePlaylistIntent

    data object OnClickSelectAll : DataMigrationSharePlaylistIntent

    data object OnClickClearCheckedList : DataMigrationSharePlaylistIntent
}
