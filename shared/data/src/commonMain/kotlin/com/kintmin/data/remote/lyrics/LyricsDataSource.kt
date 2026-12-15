package com.kintmin.data.remote.lyrics


interface LyricsDataSource {
    suspend fun search(query: String): Result<List<LyricsSearchResultDto>>
}
