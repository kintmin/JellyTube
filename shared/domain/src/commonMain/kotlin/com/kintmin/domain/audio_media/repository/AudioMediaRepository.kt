package com.kintmin.domain.audio_media.repository

import com.kintmin.domain.audio_media.model.AddedAudioMedia
import com.kintmin.domain.audio_media.model.AudioExportTarget
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.model.DeviceAudioFolder
import com.kintmin.domain.audio_media.model.DeviceAudioRegistration
import com.kintmin.domain.audio_media.model.AudioMediaExportStatus
import com.kintmin.domain.audio_media.model.DownloadedAudioFile
import com.kintmin.domain.audio_media.model.DownloadedMedia
import com.kintmin.domain.audio_media.model.DownloadedYoutubeAudio
import com.kintmin.domain.audio_media.model.ImageFileInfo
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.youtube.model.YoutubePlaylist
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

interface AudioMediaRepository {
    /** [isSecret] 이면 받는 쪽 로그가 주소를 가린다. 담을 플레이리스트를 아는 호출자가 정한다. */
    suspend fun downloadYoutubeAudio(downloadUrl: String, isSecret: Boolean): Result<DownloadedYoutubeAudio>

    /** 영상은 받지 않고 재생목록 페이지만 읽는다. */
    suspend fun fetchYoutubePlaylist(playlistUrl: String): Result<YoutubePlaylist>

    /** 받은 썸네일을 [fileName] 으로 압축해 저장하고 확장자 붙은 이름을 돌려준다. */
    suspend fun saveThumbnail(thumbnailUrl: String, fileName: String): Result<String>

    /**
     * 이 기기에서 재생할 수 있는 형식으로 음원 파일만 받는다. 행을 만들지 않으므로 쓰지 않게 되면 호출자가 지운다.
     * 앱 프로세스 안에서 받으므로 앱이 떠 있는 동안 써야 한다.
     */
    suspend fun downloadAudioFile(downloadUrl: String): Result<DownloadedAudioFile>
    suspend fun addAudioMedia(
        downloadedAudioMedia: DownloadedMedia,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AddedAudioMedia>

    /** 같은 출처를 받는 중이면 false. 받는 일은 화면·작업 하나보다 오래 살아서 앱에 하나인 여기서 센다. */
    fun reserveDownload(source: String): Boolean

    fun releaseDownload(source: String)
    fun getAudioMediaListFlow(): Flow<List<AudioMedia>>
    suspend fun updateAudioMedia(
        id: Int,
        name: String? = null,
        artist: String? = null,
        description: String? = null,
        lyricFileFullPath: String? = null,
    ): Result<Unit>

    /** 사용자가 고른 썸네일로 바꾼다. 정본은 남겨 되돌릴 수 있게 한다. */
    suspend fun setCustomImage(id: Int, imageData: ByteArray): Result<Unit>

    /** 고른 썸네일을 떼어 정본으로 되돌린다. */
    suspend fun clearCustomImage(id: Int): Result<Unit>

    /** 정본을 다시 정한다. 고른 썸네일이 있으면 함께 뗀다. */
    suspend fun replaceImage(id: Int, imageData: ByteArray): Result<Unit>

    suspend fun updateKaraokeNumber(id: Int, tjKaraokeNumber: String): Result<Unit>

    suspend fun clearKaraokeNumber(id: Int): Result<Unit>

    suspend fun saveLyrics(text: String, synced: Boolean): Result<String>
    suspend fun getLyrics(lyricFileFullPath: String): Result<String>
    suspend fun deleteLyrics(id: Int): Result<Unit>

    /** 사용자가 가사를 붙이거나 고쳤다고 남긴다. 받을 때 자동으로 붙은 가사에는 부르지 않는다. */
    suspend fun markLyricsEdited(id: Int): Result<Unit>

    fun getRecentlyAddedListFlow(limit: Int): Flow<List<AudioMedia>>

    fun getRecentlyLyricsEditedListFlow(since: Instant, limit: Int): Flow<List<AudioMedia>>

    fun getRecentlyAudioEditedListFlow(since: Instant, limit: Int): Flow<List<AudioMedia>>

    /** 원본 가사 경로에서 파생한 변형(번역/음차) 파일을 저장한다. */
    suspend fun saveVariantLyrics(baseLyricFileFullPath: String, variant: LyricsVariant, text: String): Result<Unit>

    /** 원본 가사 경로에서 파생한 변형 파일을 읽는다. 파일이 없으면 null. */
    suspend fun getVariantLyrics(baseLyricFileFullPath: String, variant: LyricsVariant): Result<String?>

    /** 원본 가사 경로에서 파생한 변형 파일을 삭제한다. 파일이 없으면 무시한다. */
    suspend fun deleteVariantLyrics(baseLyricFileFullPath: String, variant: LyricsVariant): Result<Unit>

    suspend fun importSharedAudio(
        contentUriString: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<AddedAudioMedia>

    /** 고른 파일이 제자리에서 읽히는 기기 음원이면 가리키고, 아니면 복사로 들인다. */
    suspend fun importPickedAudio(
        contentUriString: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<DeviceAudioRegistration>

    /** 사용자가 고른 폴더 바로 안의 음원. 각 값은 [importPickedAudio] 가 복사로 들인다. iOS 외에는 실패한다. */
    suspend fun listPickedFolderAudio(folderId: String): Result<List<String>>

    /** 기기 음원을 폴더별로 묶는다. Android 외에는 실패한다. */
    suspend fun listDeviceAudioFolders(): Result<List<DeviceAudioFolder>>

    /** 원본을 복사하지 않고 가리키는 곡으로 들인다. 원본은 읽기만 한다. */
    suspend fun registerDeviceAudio(
        uri: String,
        playlistIdOnDownload: Int?,
        shouldInsertAtTopOnDownload: Boolean,
    ): Result<DeviceAudioRegistration>

    /** 원본을 기기 음악 폴더로 옮기고 곡이 그것을 가리키게 한다. 편집본은 앱에 남는다. */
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
}
