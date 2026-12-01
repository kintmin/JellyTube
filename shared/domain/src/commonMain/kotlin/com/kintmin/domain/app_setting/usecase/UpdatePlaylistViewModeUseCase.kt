package com.kintmin.domain.app_setting.usecase

import com.kintmin.domain.app_setting.model.PlaylistViewMode
import com.kintmin.domain.app_setting.repository.AppSettingRepository

class UpdatePlaylistViewModeUseCase constructor(
    private val appSettingRepository: AppSettingRepository,
) {
    suspend operator fun invoke(value: PlaylistViewMode): Result<Unit> {
        return appSettingRepository.updatePlaylistViewMode(value)
    }
}
