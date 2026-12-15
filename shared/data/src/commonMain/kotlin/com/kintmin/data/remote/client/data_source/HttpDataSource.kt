package com.kintmin.data.remote.client.data_source

interface HttpDataSource {
    suspend fun downloadImage(imageUrl: String): Result<ByteArray>
}