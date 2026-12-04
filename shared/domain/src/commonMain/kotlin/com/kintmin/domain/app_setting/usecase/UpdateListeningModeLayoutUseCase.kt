package com.kintmin.domain.app_setting.usecase

import com.kintmin.domain.app_setting.model.ListeningModeLayout
import com.kintmin.domain.app_setting.repository.AppSettingRepository

class UpdateListeningModeLayoutUseCase constructor(
    private val appSettingRepository: AppSettingRepository,
) {
    suspend operator fun invoke(value: ListeningModeLayout): Result<Unit> {
        return appSettingRepository.updateListeningModeLayout(value)
    }
}
