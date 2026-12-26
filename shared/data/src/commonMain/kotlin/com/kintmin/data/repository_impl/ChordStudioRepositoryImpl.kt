package com.kintmin.data.repository_impl

import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.domain.chord_studio.repository.ChordStudioRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChordStudioRepositoryImpl constructor(
    private val datastoreUtil: DatastoreUtil,
) : ChordStudioRepository {

    override fun getSongOptionsExpandedFlow(): Flow<Boolean> =
        datastoreUtil.getData(PreferencesKey.IsSongOptionsExpanded).map { it ?: false }

    override suspend fun updateSongOptionsExpanded(isExpanded: Boolean): Result<Unit> =
        datastoreUtil.updateData(PreferencesKey.IsSongOptionsExpanded, isExpanded)
}
