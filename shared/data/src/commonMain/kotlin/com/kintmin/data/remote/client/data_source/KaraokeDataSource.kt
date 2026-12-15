package com.kintmin.data.remote.client.data_source

import com.kintmin.data.remote.client.model.KaraokeSongDto

interface KaraokeDataSource {
    suspend fun searchBySongTitle(title: String): Result<List<KaraokeSongDto>>
}
