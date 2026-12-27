package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.AudioMediaDao
import com.kintmin.data.local_db.dao.PlaylistDao
import com.kintmin.data.local_db.dao.ThumbnailEditProjectDao
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.mapper.toDocumentJson
import com.kintmin.data.local_db.mapper.toThumbnailEditDocumentOrNull
import com.kintmin.data.local_db.mapper.toThumbnailImageFileNames
import com.kintmin.data.local_db.model.PlaylistThumbnailEditEntity
import com.kintmin.data.local_db.model.displayImageFileNameWithExt
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.thumbnail_edit.model.ImportedThumbnailImage
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditSession
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
internal class ThumbnailEditRepositoryImpl constructor(
    private val thumbnailEditProjectDao: ThumbnailEditProjectDao,
    private val audioMediaDao: AudioMediaDao,
    private val playlistDao: PlaylistDao,
    private val audioMediaFacade: AudioMediaFacade,
    private val fileManager: FileManager,
) : ThumbnailEditRepository {

    /**
     * 이 프로세스가 들여온 그림. 저장하기 전에는 어느 문서도 가리키지 않아 정리가 고아로 본다.
     * 저장하지 않고 나간 것은 다음 실행의 정리가 거둔다.
     */
    private val importedFileNames = MutableStateFlow(emptySet<String>())

    override suspend fun fetchEditSession(
        target: ThumbnailEditTarget,
        targetId: Int,
    ): Result<ThumbnailEditSession> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val documentJson = when (target) {
                ThumbnailEditTarget.AudioMedia ->
                    thumbnailEditProjectDao.getByAudioMediaId(targetId)?.documentJson

                ThumbnailEditTarget.Playlist ->
                    thumbnailEditProjectDao.getByPlaylistId(targetId)?.documentJson
            }
            val document = documentJson?.toThumbnailEditDocumentOrNull()

            if (target == ThumbnailEditTarget.AudioMedia) {
                document?.baseImageFileNameWithExt
                    ?.takeIf { hasImageFile(it) }
                    ?.let { audioMediaFacade.separateOriginalImage(targetId, it) }
            }

            val (baseImageFileNameWithExt, isCustomImage) = when (target) {
                ThumbnailEditTarget.AudioMedia -> audioMediaDao.getDataById(targetId)
                    .let { it.displayImageFileNameWithExt to (it.customImageFileNameWithExt != null) }

                ThumbnailEditTarget.Playlist -> playlistDao.getPlaylistById(targetId)
                    .let { it.imageFileNameWithExt to it.isCustomImage }
            }

            val fileNames = buildSet {
                baseImageFileNameWithExt?.let { add(it) }
                document?.imageLayers?.forEach { add(it.imageFileNameWithExt) }
            }

            ThumbnailEditSession(
                document = document,
                baseImageFileNameWithExt = baseImageFileNameWithExt,
                imageFullPaths = fileNames.mapNotNull { fileName ->
                    fileManager.getImageFileFullPath(fileName).getOrNull()?.let { fileName to it }
                }.toMap(),
                isCustomImage = isCustomImage,
                // 옮겨 온 곡인데 원본 파일이 없으면 정본이 꾸민 결과라 되돌릴 곳이 없다.
                canRestoreOriginal = target == ThumbnailEditTarget.Playlist || isCustomImage || document == null ||
                    document.baseImageFileNameWithExt == baseImageFileNameWithExt,
            )
        }
    }

    override fun observeHasEditDocument(target: ThumbnailEditTarget, targetId: Int): Flow<Boolean> =
        when (target) {
            ThumbnailEditTarget.AudioMedia -> thumbnailEditProjectDao.observeExistsByAudioMediaId(targetId)
            ThumbnailEditTarget.Playlist -> thumbnailEditProjectDao.observeExistsByPlaylistId(targetId)
        }

    override suspend fun importImage(
        imageData: ByteArray,
        ext: String,
    ): Result<ImportedThumbnailImage> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val fileName = Uuid.random().toString()
            val fileNameWithExt = "$fileName.$ext"
            // 파일이 생기기 전에 올린다. 순서가 뒤집히면 그 사이에 이상 데이터 정리가 먼저 거둬 간다.
            importedFileNames.update { it + fileNameWithExt }
            fileManager.saveEncodedImage(imageData = imageData, fileName = fileName, ext = ext).getOrThrow()

            ImportedThumbnailImage(
                fileNameWithExt = fileNameWithExt,
                fileFullPath = fileManager.getImageFileFullPath(fileNameWithExt).getOrThrow(),
            )
        }
    }

    /**
     * 그림을 먼저 붙이고 문서를 그다음에 저장한다. 문서가 먼저 들어가면 그림이 바뀌지 않은 채
     * 꾸민 기록만 남아, 다시 열었을 때 화면과 저장된 썸네일이 어긋난다.
     * 확장자는 그림을 만든 쪽이 정한다 — 플랫폼마다 쓸 수 있는 인코더가 다르다.
     */
    override suspend fun applyDocument(
        target: ThumbnailEditTarget,
        targetId: Int,
        document: ThumbnailEditDocument,
        imageData: ByteArray,
        imageExt: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            // 문서의 바탕이 옛 고른 그림을 가리킬 수 있다. 지우면 다시 열 때 바탕이 비어 있다.
            val keepFileNames = document.imageLayers.map { it.imageFileNameWithExt }.toSet()
            when (target) {
                ThumbnailEditTarget.AudioMedia -> applyToAudioMedia(targetId, imageData, imageExt, keepFileNames)
                ThumbnailEditTarget.Playlist -> applyToPlaylist(targetId, imageData, imageExt, keepFileNames)
            }
            upsertDocument(target = target, targetId = targetId, document = document)
        }
    }

    override suspend fun saveDocument(
        target: ThumbnailEditTarget,
        targetId: Int,
        document: ThumbnailEditDocument,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching { upsertDocument(target = target, targetId = targetId, document = document) }
    }

    private suspend fun applyToAudioMedia(
        audioMediaId: Int,
        imageData: ByteArray,
        imageExt: String,
        keepFileNames: Set<String>,
    ) {
        val fileName = Uuid.random().toString()
        fileManager.saveEncodedImage(imageData = imageData, fileName = fileName, ext = imageExt).getOrThrow()

        val fileNameWithExt = "$fileName.$imageExt"
        suspendRunCatching { audioMediaFacade.applyCustomImage(audioMediaId, fileNameWithExt) }
            .onFailure { deleteImageFile(fileNameWithExt) }
            .getOrThrow()
            .filterNot { it in keepFileNames }
            .forEach { deleteImageFile(it) }
    }

    private suspend fun applyToPlaylist(
        playlistId: Int,
        imageData: ByteArray,
        imageExt: String,
        keepFileNames: Set<String>,
    ) {
        // 같은 이름을 덮어쓰면 이미지 캐시가 경로를 키로 써서 옛 그림이 남는다.
        val fileName = "playlist_${playlistId}_${Clock.System.now().toEpochMilliseconds()}"
        fileManager.saveEncodedImage(imageData = imageData, fileName = fileName, ext = imageExt).getOrThrow()

        val previous = playlistDao.getPlaylistById(playlistId)
        playlistDao.updatePlaylistImage(playlistId, "$fileName.$imageExt", isCustomImage = true)
        if (previous.isCustomImage && previous.imageFileNameWithExt !in keepFileNames) {
            deleteImageFile(previous.imageFileNameWithExt)
        }
    }

    private suspend fun upsertDocument(
        target: ThumbnailEditTarget,
        targetId: Int,
        document: ThumbnailEditDocument,
    ) {
        val documentJson = document.toDocumentJson()
        when (target) {
            ThumbnailEditTarget.AudioMedia -> audioMediaFacade.saveThumbnailEditDocument(targetId, documentJson)

            ThumbnailEditTarget.Playlist -> thumbnailEditProjectDao.upsert(
                PlaylistThumbnailEditEntity(playlistId = targetId, documentJson = documentJson)
            )
        }
    }

    override suspend fun saveToGallery(imageData: ByteArray, ext: String): Result<Unit> =
        fileManager.saveImageToGallery(
            imageData = imageData,
            fileNameWithExt = "thumbnail_${Clock.System.now().toEpochMilliseconds()}.$ext",
            mimeType = "image/$ext",
        )

    override suspend fun listReferencedImageFileFullPaths(): Result<List<String>> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val documentJsons = thumbnailEditProjectDao.getAllForAudioMedia().map { it.documentJson } +
                thumbnailEditProjectDao.getAllForPlaylist().map { it.documentJson }
            (documentJsons.flatMap { it.toThumbnailImageFileNames() } + importedFileNames.value)
                .distinct()
                .mapNotNull { fileManager.getImageFileFullPath(it).getOrNull() }
        }
    }

    private suspend fun hasImageFile(fileNameWithExt: String): Boolean =
        fileManager.getImageFileFullPath(fileNameWithExt).getOrNull()
            ?.let { fileManager.getFileSizeBytes(it).isSuccess } == true

    // 파일이 남아도 이상 데이터 정리가 거둬 가므로 지우기 실패로 작업 전체를 실패시키지 않는다.
    private suspend fun deleteImageFile(imageFileNameWithExt: String?) {
        imageFileNameWithExt ?: return
        fileManager.getImageFileFullPath(imageFileNameWithExt)
            .onSuccess { fileManager.deleteFileAtFullPath(it) }
    }
}
