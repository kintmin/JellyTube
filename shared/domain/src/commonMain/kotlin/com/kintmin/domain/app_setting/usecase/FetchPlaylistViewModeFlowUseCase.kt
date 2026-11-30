package com.kintmin.domain.app_setting.usecase

import com.kintmin.domain.app_setting.model.PlaylistViewMode
import com.kintmin.domain.app_setting.repository.AppSettingRepository
import kotlinx.coroutines.flow.Flow

class FetchPlaylistViewModeFlowUseCase constructor(
    private val appSettingRepository: AppSettingRepository,
) {
    operator fun invoke(): Flow<PlaylistViewMode> {
        return appSettingRepository.getPlaylistViewModeFlow()
    }
}
