package com.kintmin.presentation.ui.data_migration_share_audio

sealed interface DataMigrationShareAudioIntent {

    data class OnChangeSearchText(val searchText: String) : DataMigrationShareAudioIntent

    data class OnClickAudioItem(val audioMediaId: Int) : DataMigrationShareAudioIntent

    data object OnClickSelectAll : DataMigrationShareAudioIntent

    data object OnClickClearCheckedList : DataMigrationShareAudioIntent
}
