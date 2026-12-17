package com.kintmin.presentation.ui.data_migration_send

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface DataMigrationSendIntent {
    data object OnClickRenewCode : DataMigrationSendIntent, ThrottledIntent
    data object OnClickRecheck : DataMigrationSendIntent
}
