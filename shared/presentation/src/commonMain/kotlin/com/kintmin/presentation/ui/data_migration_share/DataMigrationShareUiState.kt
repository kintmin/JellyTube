package com.kintmin.presentation.ui.data_migration_share

data class DataMigrationShareUiState(
    val isSecretModeEnabled: Boolean = false,
    val secretPlaylistCount: Int = 0,
) {
    /** 비밀모드가 꺼져 있으면 안내를 띄우지 않는다 — 쓰지 않는 사람에게 기능을 드러내지 않는다. */
    val showsSecretNotice: Boolean get() = isSecretModeEnabled && secretPlaylistCount > 0

    companion object {
        fun getMock() = DataMigrationShareUiState(isSecretModeEnabled = true, secretPlaylistCount = 2)
    }
}
