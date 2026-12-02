package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.ThumbnailEditProjectDao
import com.kintmin.data.local_db.mapper.toDocumentJson
import com.kintmin.data.local_db.mapper.toThumbnailEditDocumentOrNull
import com.kintmin.data.local_db.model.AudioMediaThumbnailEditEntity
import com.kintmin.data.local_db.model.PlaylistThumbnailEditEntity
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

internal class ThumbnailEditRepositoryImpl constructor(
    private val thumbnailEditProjectDao: ThumbnailEditProjectDao,
) : ThumbnailEditRepository {

    override suspend fun fetchDocument(
        target: ThumbnailEditTarget,
        targetId: Int,
    ): Result<ThumbnailEditDocument?> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val documentJson = when (target) {
                ThumbnailEditTarget.AudioMedia ->
                    thumbnailEditProjectDao.getByAudioMediaId(targetId)?.documentJson

                ThumbnailEditTarget.Playlist ->
                    thumbnailEditProjectDao.getByPlaylistId(targetId)?.documentJson
            }
            documentJson?.toThumbnailEditDocumentOrNull()
        }
    }

    override suspend fun saveDocument(
        target: ThumbnailEditTarget,
        targetId: Int,
        document: ThumbnailEditDocument,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val documentJson = document.toDocumentJson()
            when (target) {
                ThumbnailEditTarget.AudioMedia -> thumbnailEditProjectDao.upsert(
                    AudioMediaThumbnailEditEntity(audioMediaId = targetId, documentJson = documentJson)
                )

                ThumbnailEditTarget.Playlist -> thumbnailEditProjectDao.upsert(
                    PlaylistThumbnailEditEntity(playlistId = targetId, documentJson = documentJson)
                )
            }
        }
    }

    override suspend fun clearDocument(
        target: ThumbnailEditTarget,
        targetId: Int,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            when (target) {
                ThumbnailEditTarget.AudioMedia -> thumbnailEditProjectDao.deleteByAudioMediaId(targetId)
                ThumbnailEditTarget.Playlist -> thumbnailEditProjectDao.deleteByPlaylistId(targetId)
            }
        }
    }
}
