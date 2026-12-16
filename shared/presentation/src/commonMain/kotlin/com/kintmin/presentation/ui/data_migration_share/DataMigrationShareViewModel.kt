package com.kintmin.presentation.ui.data_migration_share

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.FetchPlaylistsByTypeUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeEnabledFlowUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class DataMigrationShareViewModel constructor(
    fetchPlaylistsByTypeUseCase: FetchPlaylistsByTypeUseCase,
    fetchSecretModeEnabledFlowUseCase: FetchSecretModeEnabledFlowUseCase,
) : ViewModel() {

    val uiState: StateFlow<DataMigrationShareUiState> = combine(
        fetchPlaylistsByTypeUseCase(PlaylistType.SECRET),
        fetchSecretModeEnabledFlowUseCase(),
    ) { secretPlaylists, isSecretModeEnabled ->
        DataMigrationShareUiState(
            isSecretModeEnabled = isSecretModeEnabled,
            secretPlaylistCount = secretPlaylists.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DataMigrationShareUiState())
}
