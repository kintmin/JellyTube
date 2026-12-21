package com.kintmin.domain.app_update.repository

import com.kintmin.domain.app_update.model.StoreUpdate

interface StoreUpdateRepository {
    suspend fun fetchStoreUpdate(): Result<StoreUpdate?>
}
