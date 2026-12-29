package com.kintmin.data.repository_impl

import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.data.local_db.dao.AudioMediaDao
import com.kintmin.data.local_db.dao_facade.AddNewAudioMediaResult
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.mapper.toDomain
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.clampText
import com.kintmin.data.local_file.AudioFileExtensionCorrector
import com.kintmin.data.local_file.FileManager
import com.kintmin.data.remote.HttpDataSource
import com.kintmin.data.remote.youtube.transfer.YoutubeAudioDownloader
import com.kintmin.data.remote.youtube.transfer.YoutubeDownloadError
import com.kintmin.domain.audio_media.model.AddedAudioMedia
import com.kintmin.domain.audio_media.model.AlreadyDownloadedMedia
import com.kintmin.domain.audio_media.model.AudioExportTarget
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.model.AudioMediaListBySecret
import com.kintmin.domain.audio_media.model.AudioMediaExportStatus
import com.kintmin.domain.audio_media.model.DeviceAudioFolder
import com.kintmin.domain.audio_media.model.DeviceAudioRegistration
import com.kintmin.domain.audio_media.model.DownloadedAudioFile
import com.kintmin.domain.audio_media.model.DownloadedMedia
import com.kintmin.domain.audio_media.model.DownloadedYoutubeAudio
import com.kintmin.domain.audio_media.model.ImageFileInfo
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.rule.FileAudioSource
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.lyrics.rule.LyricsFile
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalUuidApi::class)
internal class AudioMediaRepositoryImpl constructor(
    private val audioMediaFacade: AudioMediaFacade,
    private val audioMediaDao: AudioMediaDao,
    private val httpDataSource: HttpDataSource,
    private val fileManager: FileManager,
    private val youtubeAudioDownloader: YoutubeAudioDownloader,
    private val datastoreUtil: DatastoreUtil,
) : AudioMediaRepository {

    override suspend fun downloadYoutubeAudio(downloadUrl: String, isSecret: Boolean): Result<DownloadedYoutubeAudio> {
        val fileName = Uuid.random().toString()
        return try {
            downloadYoutubeAudio(downloadUrl, isSecret, fileName)
        } catch (e: CancellationException) {
            // iOS 의 background 전송은 취소돼도 끝까지 가 파일이 생기고 결과만 버려진다. 이 이름으로 생긴 파일을 지운다.
            withContext(NonCancellable + Dispatchers.IO) { deleteFilesNamed(fileName) }
            throw e
        }
    }

    private suspend fun deleteFilesNamed(fileName: String) {
        fileManager.listAudioAndImageFileFullPaths().getOrNull().orEmpty()
            .filter { fileManager.getFileNameWithExt(it).getOrNull()?.startsWith(fileName) == true }
            .forEach { fileManager.deleteFileAtFullPath(it) }
    }

    private suspend fun downloadYoutubeAudio(downloadUrl: String, isSecret: Boolean, fileName: String): Result<DownloadedYoutubeAudio> =
        withContext(Dispatchers.IO) {
            suspendRunCatching {
                val downloadDto = youtubeAudioDownloader.downloadYoutubeMedia(
                    youtubeUrl = downloadUrl,
                    audioDownloadPath = fileManager.getAudioDownloadBasePath(fileName = fileName).getOrThrow(),
                    isSecret = isSecret,
                ).getOrElse { throw YoutubeDownloadError.classify(it) }
                DownloadedYoutubeAudio(
                    fileName = fileName,
                    audioFileNameWithExt = downloadDto.audioFileNameWithExt.ifBlank {
                        throw Exception("다운로드한 오디오 파일명을 확인할 수 없습니다.")
                    },
                    title = downloadDto.title,
                    thumbnailUrl = downloadDto.thumbnailDownloadUrl,
                    duration = downloadDto.duration,
                    uploader = downloadDto.uploader,
                    description = downloadDto.description,
                )
            }
        }

    override suspend fun saveThumbnail(thumbnailUrl: String, fileName: String): Result<String> =
        withContext(Dispatchers.IO) {
            suspendRunCatching {
                val image = httpDataSource.downloadImage(imageUrl = thumbnailUrl).getOrThrow()
                val ext = fileManager.saveImageWithCompression(imageData = image, fileName = fileName).getOrThrow()
                "$fileName.$ext"
            }
        }

    override suspend fun downloadAudioFile(downloadUrl: String): Result<DownloadedAudioFile> =
        withContext(Dispatchers.IO) {
            suspendRunCatching {
                val audioDownloadBasePath = fileManager.getAudioDownloadBasePath(
                    fileName = Uuid.random().toString(),
                ).getOrThrow()
                val downloadDto = youtubeAudioDownloader.downloadPlayableAudio(
                    youtubeUrl = downloadUrl,
                    audioDownloadPath = audioDownloadBasePath,
                ).getOrElse { throw YoutubeDownloadError.classify(it) }
                val downloadedName = downloadDto.audioFileNameWithExt.ifBlank {
                    throw Exception("다운로드한 오디오 파일명을 확인할 수 없습니다.")
                }
                // AVAudioFile 은 확장자를 힌트로 써서, 고른 형식과 내용이 다르면 열지 못한다.
                val audioFileNameWithExt = AudioFileExtensionCorrector(fileManager)
                    .renameToMatchContent(downloadedName) ?: downloadedName
                DownloadedAudioFile(
                    fileNameWithExt = audioFileNameWithExt,
                    fileFullPath = fileManager.getAudioFileFullPath(audioFileNameWithExt).getOrThrow(),
                    durationSeconds = downloadDto.duration.toLongOrNull(),
                )
            }
        }

    override suspend fun addAudioMedia(
        downloadedAudioMedia: DownloadedMedia,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AddedAudioMedia> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val audioMediaEntityToSave = AudioMediaEntity(
                    source = downloadedAudioMedia.downloadUrl,
                    name = downloadedAudioMedia.title,
                    artist = downloadedAudioMedia.uploader,
                    description = downloadedAudioMedia.description,
                    rawAudioDurationSeconds = downloadedAudioMedia.duration.toLongOrNull(),
                    audioFileNameWithExt = downloadedAudioMedia.audioFileNameWithExt,
                    imageFileNameWithExt = downloadedAudioMedia.imageFileNameWithExt,
                ).clampText()
                val added = audioMediaFacade.addNewAudioMedia(
                    newAudioMedia = audioMediaEntityToSave,
                    requestedPlaylistId = playlistIdOnDownload,
                    shouldInsertAtTopOnDownload = shouldInsertAtTopOnDownload,
                )
                added.toAddedAudioMedia(audioMediaEntityToSave)
            }
        }
    }

    private val downloadingSources = MutableStateFlow<Set<String>>(emptySet())

    /** 받는 일은 화면·작업 하나보다 오래 살아서 앱에 하나인 여기서 센다. */
    override fun reserveDownload(source: String): Boolean = source !in downloadingSources.getAndUpdate { it + source }

    override fun releaseDownload(source: String) {
        downloadingSources.update { it - source }
    }

    override fun isDownloading(source: String): Boolean = source in downloadingSources.value

    override fun getAudioMediaListBySecretFlow(): Flow<AudioMediaListBySecret> =
        audioMediaDao.getAudioMediaWithSecretListFlow().map { list ->
            val (secret, general) = list.partition { it.isSecret }
            AudioMediaListBySecret(
                general = general.map { it.audioMedia.toDomain(fileManager).getOrThrow() },
                secret = secret.map { it.audioMedia.toDomain(fileManager).getOrThrow() },
            )
        }

    // 일반·비밀을 따로 읽어 합치면 그 사이에 비밀로 옮겨진 곡이 양쪽에서 빠질 수 있다.
    override suspend fun getAudioMediaListIncludingSecret(): Result<List<AudioMedia>> = withContext(Dispatchers.IO) {
        suspendRunCatching { audioMediaDao.getAll().map { it.toDomain(fileManager).getOrThrow() } }
    }
    override suspend fun setCustomImage(id: Int, imageData: ByteArray): Result<Unit> =
        saveImageAndSwap(imageData) { fileNameWithExt -> audioMediaFacade.applyCustomImage(id, fileNameWithExt) }

    override suspend fun replaceImage(id: Int, imageData: ByteArray): Result<Unit> =
        saveImageAndSwap(imageData) { fileNameWithExt -> audioMediaFacade.replaceImage(id, fileNameWithExt) }

    override suspend fun clearCustomImage(id: Int): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                audioMediaFacade.clearCustomImage(id).forEach { deleteImageFile(it) }
            }
        }
    }

    /**
     * 파일을 먼저 저장하고 DB 를 바꾼다. DB 가 실패하면 방금 저장한 파일은 아무도 참조하지 않으므로
     * 그 자리에서 지운다. [swap] 이 돌려주는 옛 파일명들은 바뀐 뒤 참조가 끊긴 것이다.
     */
    private suspend fun saveImageAndSwap(
        imageData: ByteArray,
        swap: suspend (fileNameWithExt: String) -> List<String>,
    ): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val fileName = Uuid.random().toString()
                val ext = fileManager.saveImageWithCompression(imageData, fileName).getOrThrow()
                val fileNameWithExt = "$fileName.$ext"
                suspendRunCatching { swap(fileNameWithExt) }
                    .onFailure { deleteImageFile(fileNameWithExt) }
                    .getOrThrow()
                    .forEach { deleteImageFile(it) }
            }
        }
    }

    override suspend fun updateKaraokeNumber(id: Int, tjKaraokeNumber: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                audioMediaFacade.setKaraokeNumber(id, tjKaraokeNumber)
            }
        }
    }

    override suspend fun clearKaraokeNumber(id: Int): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                audioMediaFacade.setKaraokeNumber(id, tjKaraokeNumber = null)
            }
        }
    }

    override suspend fun saveLyrics(text: String, synced: Boolean): Result<String> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val fileName = Uuid.random().toString()
                val ext = fileManager.saveLyrics(text, fileName, synced).getOrThrow()
                fileManager.getLyricFileFullPath(fileNameWithExt = "$fileName.$ext").getOrThrow()
            }
        }
    }

    override suspend fun getLyrics(lyricFileFullPath: String): Result<String> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val fileNameWithExt = fileManager.getFileNameWithExt(lyricFileFullPath).getOrThrow()
                fileManager.fetchLyrics(fileNameWithExt).getOrThrow()
            }
        }
    }

    override suspend fun saveVariantLyrics(
        baseLyricFileFullPath: String,
        variant: LyricsVariant,
        text: String,
    ): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val (baseName, extName) = splitLyricFileName(baseLyricFileFullPath)
                val synced = extName.equals(LyricsFile.SYNCED_EXT, ignoreCase = true)
                fileManager.saveLyrics(text, "$baseName.${variant.infix()}", synced).getOrThrow()
                Unit
            }
        }
    }

    override suspend fun getVariantLyrics(
        baseLyricFileFullPath: String,
        variant: LyricsVariant,
    ): Result<String?> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val (baseName, extName) = splitLyricFileName(baseLyricFileFullPath)
                val variantFileNameWithExt = "$baseName.${variant.infix()}.$extName"
                fileManager.fetchLyrics(variantFileNameWithExt).getOrNull()
            }
        }
    }

    override suspend fun deleteVariantLyrics(
        baseLyricFileFullPath: String,
        variant: LyricsVariant,
    ): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val (baseName, extName) = splitLyricFileName(baseLyricFileFullPath)
                val variantFileNameWithExt = "$baseName.${variant.infix()}.$extName"
                deleteLyricFile(variantFileNameWithExt).getOrThrow()
                Unit
            }
        }
    }

    private fun splitLyricFileName(baseLyricFileFullPath: String): Pair<String, String> {
        val nameWithExt = fileManager.getFileNameWithExt(baseLyricFileFullPath).getOrThrow()
        val dotIndex = nameWithExt.lastIndexOf('.')
        if (dotIndex == -1) throw Exception("가사 파일명에서 확장자를 찾을 수 없습니다.")
        return nameWithExt.substring(0, dotIndex) to nameWithExt.substring(dotIndex + 1)
    }

    private fun LyricsVariant.infix(): String = when (this) {
        LyricsVariant.TRANSLATION -> "translate"
        LyricsVariant.TRANSLITERATION -> "transliterate"
    }

    override suspend fun deleteLyrics(id: Int): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val oldLyricFileNameWithExt = audioMediaDao.getDataById(id).lyricFileNameWithExt
                audioMediaDao.clearLyricFile(id)
                oldLyricFileNameWithExt?.let { deleteLyricFile(it) }
                Unit
            }
        }
    }

    override suspend fun markLyricsEdited(id: Int): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching { audioMediaDao.updateLyricsEditedTime(id, Clock.System.now().toEpochMilliseconds()) }
    }

    override fun getRecentlyAddedListFlow(limit: Int): Flow<List<AudioMedia>> =
        audioMediaDao.getRecentlyAddedListFlow(limit).toDomainListFlow()

    override fun getRecentlyLyricsEditedListFlow(since: Instant, limit: Int): Flow<List<AudioMedia>> =
        audioMediaDao.getRecentlyLyricsEditedListFlow(since.toEpochMilliseconds(), limit).toDomainListFlow()

    override fun getRecentlyAudioEditedListFlow(since: Instant, limit: Int): Flow<List<AudioMedia>> =
        audioMediaDao.getRecentlyAudioEditedListFlow(since.toEpochMilliseconds(), limit).toDomainListFlow()

    override fun getRecentlyThumbnailEditedListFlow(since: Instant, limit: Int): Flow<List<AudioMedia>> =
        audioMediaDao.getRecentlyThumbnailEditedListFlow(since.toEpochMilliseconds(), limit).toDomainListFlow()

    private fun Flow<List<AudioMediaEntity>>.toDomainListFlow(): Flow<List<AudioMedia>> =
        map { list -> list.map { it.toDomain(fileManager).getOrThrow() } }.flowOn(Dispatchers.IO)

    override suspend fun updateAudioMedia(
        id: Int,
        name: String?,
        artist: String?,
        description: String?,
        lyricFileFullPath: String?,
    ): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val newLyricFileNameWithExt = lyricFileFullPath?.let {
                    fileManager.getFileNameWithExt(it).getOrThrow()
                }
                // 가사를 교체하는 경우, 교체 후 orphan이 될 옛 파일명을 미리 확보한다.
                val oldLyricFileNameWithExt = newLyricFileNameWithExt?.let {
                    audioMediaDao.getDataById(id).lyricFileNameWithExt
                }

                audioMediaFacade.updateAudioMedia(
                    id = id,
                    name = name,
                    artist = artist,
                    description = description,
                    lyricFileNameWithExt = newLyricFileNameWithExt,
                )

                // 새 파일로 바뀐 경우에만 옛 파일을 정리한다. 파일 삭제 실패는 무시한다.
                if (oldLyricFileNameWithExt != null && oldLyricFileNameWithExt != newLyricFileNameWithExt) {
                    deleteLyricFile(oldLyricFileNameWithExt)
                }
            }
        }
    }

    override suspend fun importSharedAudio(
        contentUriString: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AddedAudioMedia> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val copiedInfo = fileManager.copyAudioFromContentUri(contentUriString).getOrThrow()
                val source = FileAudioSource.build(copiedInfo.sha256Hex)

                // 중복 파일 확인: 같은 SHA-256이 이미 저장된 경우 복사본을 삭제하고 에러 반환
                if (isStoredContent(source, copiedInfo.sha256Hex)) {
                    deleteAudioFile(copiedInfo.fileNameWithExt)
                    throw AlreadyDownloadedMedia()
                }

                val entity = AudioMediaEntity(
                    source = source,
                    name = copiedInfo.title ?: copiedInfo.fileNameWithExt,
                    artist = copiedInfo.artist ?: "",
                    description = "",
                    rawAudioDurationSeconds = copiedInfo.durationMs?.let { it / 1000 },
                    audioFileNameWithExt = copiedInfo.fileNameWithExt,
                    imageFileNameWithExt = copiedInfo.imageFileNameWithExt,
                ).clampText()
                val added = audioMediaFacade.addNewAudioMedia(
                    newAudioMedia = entity,
                    requestedPlaylistId = playlistIdOnDownload,
                    shouldInsertAtTopOnDownload = shouldInsertAtTopOnDownload,
                )
                added.toAddedAudioMedia(entity)
            }
        }
    }

    override suspend fun resolveDeviceAudioUri(contentUriString: String): Result<String?> =
        fileManager.resolveDeviceAudioUri(contentUriString)

    override suspend fun listPickedFolderAudio(folderId: String): Result<List<String>> =
        fileManager.listPickedFolderAudio(folderId)

    override suspend fun listDeviceAudioFolders(): Result<List<DeviceAudioFolder>> =
        fileManager.listDeviceAudio().map { files ->
            files.groupBy({ it.folder }, { it.uri })
                .map { (folder, uris) -> DeviceAudioFolder(path = folder, audioUris = uris) }
                .sortedBy { it.path.lowercase() }
        }

    /** 원본은 읽기만 한다. */
    override suspend fun registerDeviceAudio(
        uri: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<DeviceAudioRegistration> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            // 해시를 읽기 전에 거른다. 다시 등록할 때 폴더 대부분이 여기서 끝난다.
            if (audioMediaDao.existsByDeviceAudioUri(uri)) return@suspendRunCatching DeviceAudioRegistration.AlreadyExists

            val info = fileManager.readDeviceAudio(uri).getOrThrow()
            val source = FileAudioSource.build(info.sha256Hex)
            val linked = audioMediaDao.findByDeviceAudioSha256(info.sha256Hex)
            if (linked != null || audioMediaDao.findBySource(source) != null) {
                info.imageFileNameWithExt?.let { deleteImageFile(it) }
                return@suspendRunCatching if (linked != null && linked.deviceAudioUri?.let { fileManager.canReadDeviceAudio(it) } == false) {
                    audioMediaDao.relinkDeviceAudio(linked.id, uri)
                    DeviceAudioRegistration.Relinked(audioMediaDao.getDataById(linked.id).toDomain(fileManager).getOrThrow())
                } else {
                    DeviceAudioRegistration.AlreadyExists
                }
            }

            val entity = AudioMediaEntity(
                source = source,
                name = info.title ?: uri.substringAfterLast('/'),
                artist = info.artist ?: "",
                description = "",
                rawAudioDurationSeconds = info.durationMs?.let { it / 1000 },
                audioFileNameWithExt = null,
                deviceAudioUri = uri,
                deviceAudioSha256 = info.sha256Hex,
                imageFileNameWithExt = info.imageFileNameWithExt,
            ).clampText()
            val added = audioMediaFacade.addNewAudioMedia(
                newAudioMedia = entity,
                requestedPlaylistId = playlistIdOnDownload,
                shouldInsertAtTopOnDownload = shouldInsertAtTopOnDownload,
            )
            DeviceAudioRegistration.Added(added.toAddedAudioMedia(entity))
        }
    }

    /** 편집본은 앱에 남긴다. */
    override suspend fun moveAudioToDevice(id: Int): Result<AudioMedia> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val entity = audioMediaDao.getDataById(id)
            val fileName = entity.audioFileNameWithExt ?: throw IllegalStateException("이미 기기 파일을 가리키는 곡입니다.")
            val fileFullPath = fileManager.getAudioFileFullPath(fileName).getOrThrow()
            val sha256 = fileManager.computeSha256(fileFullPath).getOrThrow()
            val uri = fileManager.exportAudioToMusicFolder(
                sourceAudioFileFullPath = fileFullPath,
                title = entity.name,
                artist = entity.artist.takeIf { it.isNotBlank() },
            ).getOrThrow()
            // 음악 폴더에 이름과 크기가 같은 파일이 있으면 내보내기가 그것을 돌려준다. 그 파일을 이미 다른 곡이 가리키거나,
            // 내용이 다른 파일일 수 있다. 앱 파일을 지우고 나면 되돌릴 수 없으므로 내용까지 맞춰 본다.
            if (audioMediaDao.existsByDeviceAudioUri(uri)) {
                throw IllegalStateException("같은 파일을 가리키는 곡이 이미 있어 옮기지 않았습니다.")
            }
            if (fileManager.computeSha256(uri).getOrThrow() != sha256) {
                throw IllegalStateException("음악 폴더에 이름이 같은 다른 파일이 있어 옮기지 않았습니다.")
            }
            // 행을 먼저 바꾼다. 앱 파일을 먼저 지우면 실패했을 때 곡이 아무 파일도 가리키지 않는다.
            if (audioMediaDao.moveAudioToDevice(id, fileName, uri, sha256) == 0) {
                throw IllegalStateException("옮기는 사이에 곡이 바뀌었습니다.")
            }
            // 곡은 이미 옮겨졌다. 지우지 못한 앱 파일은 데이터 정리가 고아로 지운다.
            deleteAudioFile(fileName)
            audioMediaDao.getDataById(id).toDomain(fileManager).getOrThrow()
        }
    }

    override suspend fun getAudioFileExt(location: String): Result<String> = fileManager.getAudioFileExt(location)

    override suspend fun markAudioUnavailable(id: Int): Result<Unit> = suspendRunCatching {
        audioMediaDao.markAudioUnavailable(id, Clock.System.now().toEpochMilliseconds())
    }

    override suspend fun clearAudioUnavailable(id: Int): Result<Unit> = suspendRunCatching {
        audioMediaDao.clearAudioUnavailable(id)
    }

    override suspend fun canReadDeviceAudio(uri: String): Boolean = fileManager.canReadDeviceAudio(uri)

    override suspend fun importUploadedAudio(
        uploadedFileFullPath: String,
        originalFileName: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AddedAudioMedia> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val copiedInfo = fileManager.saveUploadedAudio(uploadedFileFullPath, originalFileName).getOrThrow()
                val source = FileAudioSource.build(copiedInfo.sha256Hex)

                if (isStoredContent(source, copiedInfo.sha256Hex)) {
                    deleteAudioFile(copiedInfo.fileNameWithExt)
                    throw AlreadyDownloadedMedia()
                }

                val entity = AudioMediaEntity(
                    source = source,
                    name = copiedInfo.title ?: copiedInfo.fileNameWithExt,
                    artist = copiedInfo.artist ?: "",
                    description = "",
                    rawAudioDurationSeconds = copiedInfo.durationMs?.let { it / 1000 },
                    audioFileNameWithExt = copiedInfo.fileNameWithExt,
                    imageFileNameWithExt = copiedInfo.imageFileNameWithExt,
                ).clampText()
                val added = audioMediaFacade.addNewAudioMedia(
                    newAudioMedia = entity,
                    requestedPlaylistId = playlistIdOnDownload,
                    shouldInsertAtTopOnDownload = shouldInsertAtTopOnDownload,
                )
                added.toAddedAudioMedia(entity)
            }
        }
    }

    private fun AddNewAudioMediaResult.toAddedAudioMedia(entity: AudioMediaEntity): AddedAudioMedia {
        return AddedAudioMedia(
            audioMedia = entity.copy(id = audioMediaId).toDomain(fileManager).getOrThrow(),
            totalPlaylistMediaCount = totalPlaylist.audioMediaCount,
            totalPlaylistId = totalPlaylistId,
            resolvedPlaylistIdOnDownload = resolvedPlaylistId,
        )
    }

    override suspend fun deleteDownloadedFile(downloadedAudioMedia: DownloadedMedia): Result<Unit> {
       return suspendRunCatching {
           deleteAudioFile(downloadedAudioMedia.audioFileNameWithExt).getOrThrow()
           downloadedAudioMedia.imageFileNameWithExt?.let { deleteImageFile(it).getOrThrow() }
       }
    }

    override suspend fun deleteAudioMedia(id: Int): Result<Unit> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            val data = audioMediaDao.getDataById(id)
            audioMediaFacade.deleteAudioMedia(id)

            // 파일 삭제 실패해도 에러를 발생시키지 않는다
            coroutineScope {
                // 기기의 원본(파일명 없음)은 사용자가 다른 앱에서도 쓰는 파일이라 지우지 않는다.
                data.audioFileNameWithExt?.let { launch { deleteAudioFile(it) } }
                // 편집본은 원본과 같이 지워야 한다
                data.editedAudioFileNameWithExt?.let {
                    launch {
                        deleteAudioFile(it)
                    }
                }
                data.imageFileNameWithExt?.let {
                    launch {
                        deleteImageFile(it)
                    }
                }
                data.customImageFileNameWithExt?.let {
                    launch {
                        deleteImageFile(it)
                    }
                }
            }
        }
    }

    override suspend fun deleteOrphanAudioMedia(): Result<List<AudioMedia>> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            audioMediaFacade.deleteOrphanAudioMedia()
                .mapNotNull { entity -> entity.toDomain(fileManager).getOrNull() }
        }
    }

    override suspend fun getFileSizeBytes(fileFullPath: String): Result<Long> =
        fileManager.getFileSizeBytes(fileFullPath)

    override suspend fun getImageFileInfo(fileFullPath: String): Result<ImageFileInfo> =
        fileManager.getImageFileInfo(fileFullPath)

    override suspend fun deleteFileAtFullPath(fileFullPath: String): Result<Unit> =
        fileManager.deleteFileAtFullPath(fileFullPath)

    override suspend fun listAudioAndImageFileFullPaths(): Result<List<String>> =
        fileManager.listAudioAndImageFileFullPaths()

    override suspend fun exportAudioMediaToDevice(
        audioFileFullPath: String,
        title: String,
        artist: String,
        targetList: List<AudioExportTarget>,
    ): Result<AudioMediaExportStatus> = fileManager.exportAudioToPublicStorage(
        sourceAudioFileFullPath = audioFileFullPath,
        title = title,
        artist = artist.takeIf { it.isNotBlank() },
        targetList = targetList,
    ).map { exported ->
        if (exported.alreadyExported) {
            AudioMediaExportStatus.ALREADY_EXPORTED
        } else {
            AudioMediaExportStatus.EXPORTED
        }
    }

    // 저장 파일명(WithExt)과 카테고리를 아는 호출부에서만 사용한다. 카테고리별 디렉토리로 경로를 해석해 삭제한다.
    /** 기기로 옮긴 곡은 출처가 받은 주소로 남아, 출처만으로는 같은 내용을 찾지 못한다. */
    private suspend fun isStoredContent(source: String, sha256: String): Boolean =
        suspendRunCatching { audioMediaDao.getDataBySource(source) }.isSuccess ||
            audioMediaDao.findByDeviceAudioSha256(sha256) != null

    private suspend fun deleteAudioFile(fileNameWithExt: String): Result<Unit> =
        fileManager.getAudioFileFullPath(fileNameWithExt).mapCatching {
            fileManager.deleteFileAtFullPath(it).getOrThrow()
        }

    private suspend fun deleteImageFile(fileNameWithExt: String): Result<Unit> =
        fileManager.getImageFileFullPath(fileNameWithExt).mapCatching {
            fileManager.deleteFileAtFullPath(it).getOrThrow()
        }

    private suspend fun deleteLyricFile(fileNameWithExt: String): Result<Unit> =
        fileManager.getLyricFileFullPath(fileNameWithExt).mapCatching {
            fileManager.deleteFileAtFullPath(it).getOrThrow()
        }

    override fun getHasShownNotificationNoticeFlow(): Flow<Boolean> {
        return datastoreUtil.getData(PreferencesKey.HasShownNotificationNotice).map { it ?: false }
    }

    override suspend fun markNotificationNoticeShown(): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.HasShownNotificationNotice, true)
    }
}
