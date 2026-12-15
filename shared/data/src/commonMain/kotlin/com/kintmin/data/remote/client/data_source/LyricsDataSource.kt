package com.kintmin.data.remote.client.data_source

import com.kintmin.data.remote.client.model.LyricsSearchResultDto

interface LyricsDataSource {
    suspend fun search(query: String): Result<List<LyricsSearchResultDto>>
}
