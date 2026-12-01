package com.kintmin.presentation.ui.setting.data_migration_send

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface SettingDataMigrationSendIntent {
    data object OnClickRenewCode : SettingDataMigrationSendIntent, ThrottledIntent
    data object OnClickRecheck : SettingDataMigrationSendIntent
}
