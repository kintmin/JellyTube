package com.kintmin.data.remote.client.lyrics


interface LyricsDataSource {
    suspend fun search(query: String): Result<List<LyricsSearchResultDto>>
}
