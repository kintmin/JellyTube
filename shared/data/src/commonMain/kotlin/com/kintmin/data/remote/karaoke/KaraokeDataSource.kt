package com.kintmin.data.remote.karaoke


interface KaraokeDataSource {
    suspend fun searchBySongTitle(title: String): Result<List<KaraokeSongDto>>
}
