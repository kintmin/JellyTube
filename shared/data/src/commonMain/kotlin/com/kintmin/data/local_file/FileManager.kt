package com.kintmin.data.local_file

import com.kintmin.data.local_file.model.CopiedAudioDto
import com.kintmin.data.local_file.model.DeviceAudioFileDto
import com.kintmin.data.local_file.model.DeviceAudioMetadataDto
import com.kintmin.data.local_file.model.ExportedAudioDto
import com.kintmin.domain.audio_media.model.AudioExportTarget
import com.kintmin.domain.audio_media.model.ImageFileInfo

/** 날짜 파일이 이 개수를 넘으면 오래된 것부터 지운다. */
internal const val MAX_LOG_FILE_COUNT = 14

interface FileManager {
    fun getFileNameWithExt(fileFullPath: String): Result<String>

    fun getAudioDownloadBasePath(fileName: String): Result<String>

    fun getAudioFileFullPath(fileNameWithExt: String): Result<String>
    fun getImageFileFullPath(fileNameWithExt: String): Result<String>
    fun getLyricFileFullPath(fileNameWithExt: String): Result<String>

    /** 데이터 이전으로 받는 파일을 반영 전까지 두는 곳. 음원 디렉터리와 같은 볼륨이어야 옮기기가 원자적이다. */
    fun getMigrationStagingDirPath(): Result<String>

    fun getInstallIdDirPath(): Result<String>

    suspend fun saveImageWithCompression(imageData: ByteArray, fileName: String): Result<String>

    /** 이미 인코딩된 그림을 그대로 쓴다. 편집 결과처럼 크기와 포맷을 우리가 정한 경우다. */
    suspend fun saveEncodedImage(imageData: ByteArray, fileName: String, ext: String): Result<Unit>

    suspend fun copyImageFile(sourceFileNameWithExt: String, targetFileName: String): Result<String>

    suspend fun saveLyrics(text: String, fileName: String, synced: Boolean): Result<String>
    suspend fun fetchLyrics(fileNameWithExt: String): Result<String>

    suspend fun copyAudioFromContentUri(contentUriString: String): Result<CopiedAudioDto>

    /** 고른 음원의 확장자를 뺀 파일 이름. 알 수 없으면 빈 문자열이다. */
    suspend fun getAudioTitle(contentUriString: String): Result<String>

    /** 멜로디에 얹을 음원을 곡 폴더와 따로 복사하고 그 이름을 돌려준다. */
    suspend fun copyMelodyMaterial(contentUriString: String): Result<String>

    fun getMelodyMaterialFullPath(fileNameWithExt: String): Result<String>

    suspend fun listMelodyMaterialFullPaths(): Result<List<String>>

    /** 사용자가 고른 폴더(bookmark) 바로 안의 음원. 돌려준 값은 [copyAudioFromContentUri] 가 받는다. iOS 만 한다. */
    suspend fun listPickedFolderAudio(folderId: String): Result<List<String>>

    /** [sourceFileFullPath] 의 파일은 옮겨질 수 있다. 호출 뒤 그 경로를 다시 읽지 않는다. */
    suspend fun saveUploadedAudio(sourceFileFullPath: String, originalFileName: String): Result<CopiedAudioDto>

    /** 앱이 MediaStore 로 읽을 수 있는 기기 음원 전부. 권한이 없으면 실패한다. */
    suspend fun listDeviceAudio(): Result<List<DeviceAudioFileDto>>

    /**
     * 고르거나 공유받은 URI 를 앱이 계속 읽을 수 있는 MediaStore 음원 URI 로 바꾼다. 받은 URI 의 권한은
     * 그 순간에만 유효하므로, 바꾸지 못하면(권한이 없거나 MediaStore 가 모르는 파일) null 이고 복사로 들인다.
     */
    suspend fun resolveDeviceAudioUri(contentUriString: String): Result<String?>

    /** 원본을 앱으로 옮기지 않고 해시와 태그만 읽는다. 내장 그림은 앱 이미지로 저장한다. */
    suspend fun readDeviceAudio(uri: String): Result<DeviceAudioMetadataDto>

    suspend fun canReadDeviceAudio(uri: String): Boolean

    /** 내장 그림을 앱 이미지로 저장하고 그 이름을 돌려준다. 그림이 없으면 null. */
    suspend fun extractDeviceAudioImage(uri: String): Result<String?>

    /** 앱 파일 경로와 기기 원본 URI 를 모두 받는다. */
    suspend fun computeSha256(location: String): Result<String>

    /** [sourceAudioFileFullPath] 는 기기 원본 URI 여도 된다. */
    suspend fun exportAudioToPublicStorage(
        sourceAudioFileFullPath: String,
        title: String,
        artist: String?,
        targetList: List<AudioExportTarget>,
    ): Result<ExportedAudioDto>

    /** 음악 폴더에 넣고 그 MediaStore URI 를 돌려준다. 같은 이름·크기의 파일이 이미 있으면 그것을 돌려준다. */
    suspend fun exportAudioToMusicFolder(
        sourceAudioFileFullPath: String,
        title: String,
        artist: String?,
    ): Result<String>

    /** 갤러리(사진 앱)에 새 사진으로 넣는다. */
    suspend fun saveImageToGallery(imageData: ByteArray, fileNameWithExt: String, mimeType: String): Result<Unit>

    /** 확장자. 기기 원본 URI 는 확장자가 없어 형식을 따로 읽는다. */
    suspend fun getAudioFileExt(location: String): Result<String>

    /** 앱 파일 경로와 기기 원본 URI 를 모두 받는다. */
    suspend fun getFileSizeBytes(fileFullPath: String): Result<Long>

    suspend fun getImageFileInfo(fileFullPath: String): Result<ImageFileInfo>

    suspend fun deleteFileAtFullPath(fileFullPath: String): Result<Unit>

    suspend fun listAudioAndImageFileFullPaths(): Result<List<String>>

    fun clearDiskCache(): Result<Unit>

    suspend fun appendAppLog(date: String, line: String): Result<Unit>
    suspend fun fetchAppLogDateList(): Result<List<String>>
    suspend fun fetchAppLogLineList(date: String): Result<List<String>>
    suspend fun fetchAppLogFileFullPaths(): Result<List<String>>
}
