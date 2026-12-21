package com.kintmin.data.repository_impl

import com.kintmin.data.remote.store.StoreUpdateDataSource
import com.kintmin.domain.app_update.model.StoreUpdate
import com.kintmin.domain.app_update.repository.StoreUpdateRepository

internal class StoreUpdateRepositoryImpl(
    private val storeUpdateDataSource: StoreUpdateDataSource,
) : StoreUpdateRepository {

    override suspend fun fetchStoreUpdate(): Result<StoreUpdate?> =
        storeUpdateDataSource.fetchUpdatePageUrl().map { url -> url?.let(::StoreUpdate) }
}
