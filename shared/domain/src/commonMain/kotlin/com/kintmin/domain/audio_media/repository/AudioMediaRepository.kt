package com.kintmin.domain.audio_media.repository

import com.kintmin.domain.audio_media.model.AddedAudioMedia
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
import com.kintmin.domain.lyrics.model.LyricsVariant
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

interface AudioMediaRepository {
    suspend fun downloadYoutubeAudio(downloadUrl: String, isSecret: Boolean): Result<DownloadedYoutubeAudio>

    suspend fun saveThumbnail(thumbnailUrl: String, fileName: String): Result<String>

    suspend fun downloadAudioFile(downloadUrl: String): Result<DownloadedAudioFile>
    suspend fun addAudioMedia(
        downloadedAudioMedia: DownloadedMedia,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AddedAudioMedia>

    fun reserveDownload(source: String): Boolean

    fun releaseDownload(source: String)

    fun isDownloading(source: String): Boolean

    fun getAudioMediaListBySecretFlow(): Flow<AudioMediaListBySecret>
    suspend fun getAudioMediaListIncludingSecret(): Result<List<AudioMedia>>
    suspend fun updateAudioMedia(
        id: Int,
        name: String? = null,
        artist: String? = null,
        description: String? = null,
        lyricFileFullPath: String? = null,
    ): Result<Unit>

    suspend fun setCustomImage(id: Int, imageData: ByteArray): Result<Unit>

    suspend fun clearCustomImage(id: Int): Result<Unit>

    suspend fun replaceImage(id: Int, imageData: ByteArray): Result<Unit>

    suspend fun updateKaraokeNumber(id: Int, tjKaraokeNumber: String): Result<Unit>

    suspend fun clearKaraokeNumber(id: Int): Result<Unit>

    suspend fun saveLyrics(text: String, synced: Boolean): Result<String>
    suspend fun getLyrics(lyricFileFullPath: String): Result<String>
    suspend fun deleteLyrics(id: Int): Result<Unit>

    suspend fun markLyricsEdited(id: Int): Result<Unit>

    fun getRecentlyAddedListFlow(limit: Int): Flow<List<AudioMedia>>

    fun getRecentlyLyricsEditedListFlow(since: Instant, limit: Int): Flow<List<AudioMedia>>

    fun getRecentlyAudioEditedListFlow(since: Instant, limit: Int): Flow<List<AudioMedia>>

    fun getRecentlyThumbnailEditedListFlow(since: Instant, limit: Int): Flow<List<AudioMedia>>

    suspend fun saveVariantLyrics(baseLyricFileFullPath: String, variant: LyricsVariant, text: String): Result<Unit>

    suspend fun getVariantLyrics(baseLyricFileFullPath: String, variant: LyricsVariant): Result<String?>

    suspend fun deleteVariantLyrics(baseLyricFileFullPath: String, variant: LyricsVariant): Result<Unit>

    suspend fun importSharedAudio(
        contentUriString: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AddedAudioMedia>

    suspend fun resolveDeviceAudioUri(contentUriString: String): Result<String?>

    suspend fun listPickedFolderAudio(folderId: String): Result<List<String>>

    suspend fun listDeviceAudioFolders(): Result<List<DeviceAudioFolder>>

    suspend fun registerDeviceAudio(
        uri: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<DeviceAudioRegistration>

    suspend fun moveAudioToDevice(id: Int): Result<AudioMedia>

    suspend fun markAudioUnavailable(id: Int): Result<Unit>
    suspend fun clearAudioUnavailable(id: Int): Result<Unit>
    suspend fun canReadDeviceAudio(uri: String): Boolean

    suspend fun importUploadedAudio(
        uploadedFileFullPath: String,
        originalFileName: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AddedAudioMedia>

    suspend fun deleteDownloadedFile(downloadedAudioMedia: DownloadedMedia): Result<Unit>
    suspend fun deleteAudioMedia(id: Int): Result<Unit>

    suspend fun deleteOrphanAudioMedia(): Result<List<AudioMedia>>

    suspend fun getFileSizeBytes(fileFullPath: String): Result<Long>
    suspend fun getAudioFileExt(location: String): Result<String>
    suspend fun getImageFileInfo(fileFullPath: String): Result<ImageFileInfo>
    suspend fun deleteFileAtFullPath(fileFullPath: String): Result<Unit>
    suspend fun listAudioAndImageFileFullPaths(): Result<List<String>>

    suspend fun exportAudioMediaToDevice(
        audioFileFullPath: String,
        title: String,
        artist: String,
        targetList: List<AudioExportTarget>,
    ): Result<AudioMediaExportStatus>

    fun getHasShownNotificationNoticeFlow(): Flow<Boolean>
    suspend fun markNotificationNoticeShown(): Result<Unit>
}
