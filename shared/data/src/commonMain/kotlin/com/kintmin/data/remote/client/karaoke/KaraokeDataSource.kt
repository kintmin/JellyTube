package com.kintmin.data.remote.client.karaoke


interface KaraokeDataSource {
    suspend fun searchBySongTitle(title: String): Result<List<KaraokeSongDto>>
}
