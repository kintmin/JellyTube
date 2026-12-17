package com.kintmin.data.remote

interface HttpDataSource {
    suspend fun downloadImage(imageUrl: String): Result<ByteArray>
}