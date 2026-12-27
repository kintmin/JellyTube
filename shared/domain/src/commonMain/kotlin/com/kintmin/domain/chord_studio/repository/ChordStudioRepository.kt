package com.kintmin.domain.chord_studio.repository

import kotlinx.coroutines.flow.Flow

interface ChordStudioRepository {

    fun getSongOptionsExpandedFlow(): Flow<Boolean>

    suspend fun updateSongOptionsExpanded(isExpanded: Boolean): Result<Unit>
}
