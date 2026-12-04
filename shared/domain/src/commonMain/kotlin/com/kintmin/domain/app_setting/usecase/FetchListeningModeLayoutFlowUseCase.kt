package com.kintmin.domain.app_setting.usecase

import com.kintmin.domain.app_setting.model.ListeningModeLayout
import com.kintmin.domain.app_setting.repository.AppSettingRepository
import kotlinx.coroutines.flow.Flow

class FetchListeningModeLayoutFlowUseCase constructor(
    private val appSettingRepository: AppSettingRepository,
) {
    operator fun invoke(): Flow<ListeningModeLayout> {
        return appSettingRepository.getListeningModeLayoutFlow()
    }
}
