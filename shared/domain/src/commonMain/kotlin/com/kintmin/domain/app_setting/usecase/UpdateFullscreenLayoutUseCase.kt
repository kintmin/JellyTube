package com.kintmin.domain.app_setting.usecase

import com.kintmin.domain.app_setting.model.FullscreenLayout
import com.kintmin.domain.app_setting.repository.AppSettingRepository

class UpdateFullscreenLayoutUseCase constructor(
    private val appSettingRepository: AppSettingRepository,
) {
    suspend operator fun invoke(value: FullscreenLayout): Result<Unit> {
        return appSettingRepository.updateFullscreenLayout(value)
    }
}
