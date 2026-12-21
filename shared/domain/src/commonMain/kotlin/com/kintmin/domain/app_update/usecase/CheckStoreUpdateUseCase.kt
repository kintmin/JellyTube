package com.kintmin.domain.app_update.usecase

import com.kintmin.domain.app_update.model.StoreUpdate
import com.kintmin.domain.app_update.repository.StoreUpdateRepository

class CheckStoreUpdateUseCase(
    private val storeUpdateRepository: StoreUpdateRepository,
) {
    suspend operator fun invoke(): Result<StoreUpdate?> = storeUpdateRepository.fetchStoreUpdate()
}
