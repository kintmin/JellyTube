package com.kintmin.presentation.ui.data_migration_share_melody_project

sealed interface DataMigrationShareMelodyProjectIntent {

    data class OnShowProject(val projectId: Int) : DataMigrationShareMelodyProjectIntent

    data class OnClickProjectItem(val projectId: Int) : DataMigrationShareMelodyProjectIntent

    data class OnDragSelectItems(val checkedIds: Set<Int>) : DataMigrationShareMelodyProjectIntent

    data object OnClickSelectAll : DataMigrationShareMelodyProjectIntent

    data object OnClickClearCheckedList : DataMigrationShareMelodyProjectIntent
}
