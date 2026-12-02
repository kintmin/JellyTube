package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.PlaylistDao
import com.kintmin.data.local_db.dao.ThumbnailEditProjectDao
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.mapper.toDocumentJson
import com.kintmin.data.local_db.mapper.toThumbnailEditDocumentOrNull
import com.kintmin.data.local_db.model.AudioMediaThumbnailEditEntity
import com.kintmin.data.local_db.model.PlaylistThumbnailEditEntity
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
internal class ThumbnailEditRepositoryImpl constructor(
    private val thumbnailEditProjectDao: ThumbnailEditProjectDao,
    private val playlistDao: PlaylistDao,
    private val audioMediaFacade: AudioMediaFacade,
    private val fileManager: FileManager,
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
        suspendRunCatching { upsertDocument(target = target, targetId = targetId, document = document) }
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

    /**
     * 그림을 먼저 붙이고 문서를 그다음에 저장한다. 문서가 먼저 들어가면 그림이 바뀌지 않은 채
     * 꾸민 기록만 남아, 다시 열었을 때 화면과 저장된 썸네일이 어긋난다.
     */
    override suspend fun applyDocument(
        target: ThumbnailEditTarget,
        targetId: Int,
        document: ThumbnailEditDocument,
        imageData: ByteArray,
        imageExt: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            when (target) {
                ThumbnailEditTarget.AudioMedia -> applyToAudioMedia(targetId, imageData, imageExt)
                ThumbnailEditTarget.Playlist -> applyToPlaylist(targetId, imageData, imageExt)
            }
            upsertDocument(target = target, targetId = targetId, document = document)
        }
    }

    private suspend fun applyToAudioMedia(audioMediaId: Int, imageData: ByteArray, imageExt: String) {
        val fileName = Uuid.random().toString()
        fileManager.saveEncodedImage(imageData = imageData, fileName = fileName, ext = imageExt).getOrThrow()

        val fileNameWithExt = "$fileName.$imageExt"
        suspendRunCatching { audioMediaFacade.applyCustomImage(audioMediaId, fileNameWithExt) }
            .onFailure { deleteImageFile(fileNameWithExt) }
            .getOrThrow()
            .forEach { deleteImageFile(it) }
    }

    private suspend fun applyToPlaylist(playlistId: Int, imageData: ByteArray, imageExt: String) {
        // 같은 이름을 덮어쓰면 이미지 캐시가 경로를 키로 써서 옛 그림이 남는다.
        val fileName = "playlist_${playlistId}_${Clock.System.now().toEpochMilliseconds()}"
        fileManager.saveEncodedImage(imageData = imageData, fileName = fileName, ext = imageExt).getOrThrow()

        val previous = playlistDao.getPlaylistById(playlistId)
        playlistDao.updatePlaylistImage(playlistId, "$fileName.$imageExt", isCustomImage = true)
        if (previous.isCustomImage) deleteImageFile(previous.imageFileNameWithExt)
    }

    private suspend fun upsertDocument(
        target: ThumbnailEditTarget,
        targetId: Int,
        document: ThumbnailEditDocument,
    ) {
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

    // 파일이 남아도 이상 데이터 정리가 거둬 가므로 지우기 실패로 작업 전체를 실패시키지 않는다.
    private suspend fun deleteImageFile(imageFileNameWithExt: String?) {
        imageFileNameWithExt ?: return
        fileManager.getImageFileFullPath(imageFileNameWithExt)
            .onSuccess { fileManager.deleteFileAtFullPath(it) }
    }
}
