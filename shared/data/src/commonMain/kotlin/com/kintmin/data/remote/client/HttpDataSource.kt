package com.kintmin.data.remote.client

interface HttpDataSource {
    suspend fun downloadImage(imageUrl: String): Result<ByteArray>
}