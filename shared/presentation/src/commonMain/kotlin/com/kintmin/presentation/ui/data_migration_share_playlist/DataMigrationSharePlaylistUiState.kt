package com.kintmin.presentation.ui.data_migration_share_playlist

import com.kintmin.presentation.ui.data_migration_share_playlist.list.DataMigrationSharePlaylistListItemUiState

data class DataMigrationSharePlaylistUiState(
    val playlistList: List<DataMigrationSharePlaylistListItemUiState> = emptyList(),
    val checkedPlaylistIdList: List<Int> = emptyList(),
) {
    val checkedCount: Int get() = checkedPlaylistIdList.size
    val isAllChecked: Boolean get() = playlistList.isNotEmpty() && checkedCount == playlistList.size
    val isSendEnabled: Boolean get() = checkedCount > 0

    companion object {
        fun getMock() = DataMigrationSharePlaylistUiState(
            playlistList = DataMigrationSharePlaylistListItemUiState.getMockList(),
            checkedPlaylistIdList = DataMigrationSharePlaylistListItemUiState.getMockList()
                .filter { it.isChecked }.map { it.id },
        )
    }
}
