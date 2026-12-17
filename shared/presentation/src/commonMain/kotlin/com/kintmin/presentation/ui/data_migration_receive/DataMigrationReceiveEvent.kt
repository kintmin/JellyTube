package com.kintmin.presentation.ui.data_migration_receive

sealed interface DataMigrationReceiveEvent {
    data object NavigateToBack : DataMigrationReceiveEvent
    data class ShowToast(val message: String) : DataMigrationReceiveEvent
}
