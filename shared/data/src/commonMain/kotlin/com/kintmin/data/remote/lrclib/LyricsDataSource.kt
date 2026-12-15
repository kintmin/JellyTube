package com.kintmin.data.remote.lrclib


interface LyricsDataSource {
    suspend fun search(query: String): Result<List<LyricsSearchResultDto>>
}
