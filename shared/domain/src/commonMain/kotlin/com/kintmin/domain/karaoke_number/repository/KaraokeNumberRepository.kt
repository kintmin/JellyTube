package com.kintmin.domain.karaoke_number.repository

import com.kintmin.domain.karaoke_number.model.KaraokeSong

interface KaraokeNumberRepository {
    suspend fun searchBySongTitle(title: String): Result<List<KaraokeSong>>
}
