package com.kintmin.data.remote.client.data_source_impl

import com.kintmin.data.remote.client.data_source.HttpDataSource
import com.kintmin.domain.common.suspendRunCatching
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

internal class HttpDataSourceImpl constructor(
    private val client: HttpClient,
) : HttpDataSource {

    override suspend fun downloadImage(imageUrl: String): Result<ByteArray> = suspendRunCatching {
        client.get(imageUrl).body()
    }
}
