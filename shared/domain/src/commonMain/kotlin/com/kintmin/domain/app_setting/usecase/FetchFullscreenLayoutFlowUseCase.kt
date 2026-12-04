package com.kintmin.domain.app_setting.usecase

import com.kintmin.domain.app_setting.model.FullscreenLayout
import com.kintmin.domain.app_setting.repository.AppSettingRepository
import kotlinx.coroutines.flow.Flow

class FetchFullscreenLayoutFlowUseCase constructor(
    private val appSettingRepository: AppSettingRepository,
) {
    operator fun invoke(): Flow<FullscreenLayout> {
        return appSettingRepository.getFullscreenLayoutFlow()
    }
}
