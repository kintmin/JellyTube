package com.kintmin.data.local_file

import com.kintmin.data.device.isPlayableAudioExtension
import com.kintmin.data.local_file.backup.BackupFiles
import com.kintmin.data.local_file.backup.resolvedIcloudName
import com.kintmin.data.local_file.model.CopiedAudioDto
import com.kintmin.data.local_file.model.DeviceAudioFileDto
import com.kintmin.data.local_file.model.DeviceAudioMetadataDto
import com.kintmin.data.local_file.model.ExportedAudioDto
import com.kintmin.domain.audio_media.model.AudioExportTarget
import com.kintmin.domain.common.suspendRunCatching
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.convert
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.Path
import okio.Path.Companion.toPath
import platform.AVFoundation.AVMetadataCommonKeyArtist
import platform.AVFoundation.AVMetadataCommonKeyArtwork
import platform.AVFoundation.AVMetadataCommonKeyTitle
import platform.AVFoundation.AVMetadataItem
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.commonKey
import platform.AVFoundation.commonMetadata
import platform.AVFoundation.dataValue
import platform.AVFoundation.duration
import platform.AVFoundation.stringValue
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFRetain
import platform.CoreFoundation.CFTypeRef
import platform.CoreGraphics.CGImageRelease
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSDataReadingMappedIfSafe
import platform.Foundation.NSDictionary
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileCoordinator
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.ImageIO.CGImageSourceCopyPropertiesAtIndex
import platform.ImageIO.CGImageSourceCreateThumbnailAtIndex
import platform.ImageIO.CGImageSourceCreateWithData
import platform.ImageIO.kCGImagePropertyPixelHeight
import platform.ImageIO.kCGImagePropertyPixelWidth
import platform.ImageIO.kCGImageSourceCreateThumbnailFromImageAlways
import platform.ImageIO.kCGImageSourceCreateThumbnailWithTransform
import platform.ImageIO.kCGImageSourceThumbnailMaxPixelSize
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation

@OptIn(ExperimentalForeignApi::class)
internal class FileManagerImpl : FileManager {

    private companion object {

        /** iOS 에는 공개 WebP 인코더가 없어 Android(WebP 60)와 달리 JPEG 로 간다. */
        const val IMAGE_COMPRESSION_QUALITY = 0.6

        const val DEFAULT_AUDIO_EXT = "mp3"
        const val FOLDER_UNAVAILABLE = "폴더를 열 수 없습니다. 폴더를 다시 골라 주세요."
    }

    private val core = FileManagerCore(IosAppDirectories)
    private val pickedFolders = PickedFolders()

    override fun getFileNameWithExt(fileFullPath: String) = core.getFileNameWithExt(fileFullPath)

    override fun getAudioDownloadBasePath(fileName: String) = core.getAudioDownloadBasePath(fileName)

    override fun getAudioFileFullPath(fileNameWithExt: String) = core.getAudioFileFullPath(fileNameWithExt)

    override fun getImageFileFullPath(fileNameWithExt: String) = core.getImageFileFullPath(fileNameWithExt)

    override fun getLyricFileFullPath(fileNameWithExt: String) = core.getLyricFileFullPath(fileNameWithExt)

    override fun getMigrationStagingDirPath() = core.getMigrationStagingDirPath()

    override fun getInstallIdDirPath() = core.getInstallIdDirPath()

    override suspend fun saveImageWithCompression(imageData: ByteArray, fileName: String): Result<String> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            val image = decodeDownsampled(imageData) ?: error("이미지를 해석할 수 없습니다.")
            val compressed = UIImageJPEGRepresentation(image, IMAGE_COMPRESSION_QUALITY)
                ?: error("이미지를 압축할 수 없습니다.")

            val ext = "jpg"
            if (!compressed.writeToFile(imageDir() + "/$fileName.$ext", atomically = true)) {
                error("이미지를 저장할 수 없습니다.")
            }
            ext
        }
    }

    override suspend fun saveLyrics(text: String, fileName: String, synced: Boolean) = core.saveLyrics(text, fileName, synced)

    override suspend fun fetchLyrics(fileNameWithExt: String) = core.fetchLyrics(fileNameWithExt)

    /**
     * 파라미터 이름은 Android SAF 개념이지만 문자열이라 iOS 는 `file://` 주소를 그대로 받는다.
     * 들어오는 것은 시스템이 만든 앱 소유 사본(선택기 `asCopy` 의 tmp, 공유 시트의 `Documents/Inbox`)이라
     * **옮긴다.** 선택기를 `asCopy = false` 로 바꾸면 사용자 원본을 옮기게 된다.
     * 고른 폴더 안의 음원([PickedFolderAudio])은 사용자 원본이라 임시 폴더로 복사한 뒤 그 사본을 옮긴다.
     */
    override suspend fun copyAudioFromContentUri(contentUriString: String): Result<CopiedAudioDto> = suspendRunCatching {
        withContext(Dispatchers.IO) { withLocalCopy(contentUriString) { importByMoving(it) } }
    }

    override suspend fun getAudioTitle(contentUriString: String): Result<String> = suspendRunCatching {
        val fileName = PickedFolderAudio.decode(contentUriString)?.fileName
            ?: contentUriString.toLocalFilePath().orEmpty().substringAfterLast('/')
        fileName.substringBeforeLast(".")
    }

    override suspend fun copyMelodyMaterial(contentUriString: String): Result<String> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            withLocalCopy(contentUriString) { sourcePath ->
                val fileNameWithExt = "${NSUUID().UUIDString()}.${audioExtOf(sourcePath)}"
                val targetPath = getMelodyMaterialFullPath(fileNameWithExt).getOrThrow()
                if (!NSFileManager.defaultManager.moveItemAtPath(sourcePath, toPath = targetPath, error = null)) {
                    error("파일을 저장할 수 없습니다.")
                }
                fileNameWithExt
            }
        }
    }

    override fun getMelodyMaterialFullPath(fileNameWithExt: String) = core.getMelodyMaterialFullPath(fileNameWithExt)

    override suspend fun listMelodyMaterialFullPaths() = core.listMelodyMaterialFullPaths()

    /** 고른 음원을 앱이 옮겨도 되는 파일로 만들어 [block] 에 넘긴다. */
    private inline fun <T> withLocalCopy(contentUriString: String, block: (path: String) -> T): T {
        val picked = PickedFolderAudio.decode(contentUriString)
            ?: return block(contentUriString.toLocalFilePath() ?: error("파일 주소를 해석할 수 없습니다."))
        val stagingDir = NSTemporaryDirectory() + NSUUID().UUIDString()
        try {
            return block(copyPickedFolderAudio(picked, stagingDir))
        } finally {
            NSFileManager.defaultManager.removeItemAtPath(stagingDir, error = null)
        }
    }

    private fun audioExtOf(path: String): String =
        path.substringAfterLast('/').substringAfterLast('.', "").lowercase().ifBlank { DEFAULT_AUDIO_EXT }

    override suspend fun listPickedFolderAudio(folderId: String): Result<List<String>> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            withBookmarkedFolder(folderId, unavailable = { error(FOLDER_UNAVAILABLE) }) { folder, _ ->
                val path = folder.path ?: error(FOLDER_UNAVAILABLE)
                val names = NSFileManager.defaultManager.contentsOfDirectoryAtPath(path, error = null)
                    ?: error(FOLDER_UNAVAILABLE)
                val folderKey = pickedFolders.register(folderId)
                names.mapNotNull { (it as? String)?.let(::resolvedIcloudName) }
                    .filter { !it.startsWith('.') && isPlayableAudioExtension(it.substringAfterLast('.', "")) }
                    .sorted()
                    .map { PickedFolderAudio(folderKey, fileName = it).encode() }
            }
        }
    }

    /** iCloud Drive 에만 있는 파일은 조율해서 읽는 동안 내려받는다. */
    private fun copyPickedFolderAudio(picked: PickedFolderAudio, stagingDir: String): String {
        val bookmark = pickedFolders.bookmark(picked.folderKey) ?: error(FOLDER_UNAVAILABLE)
        return withBookmarkedFolder(bookmark, unavailable = { error(FOLDER_UNAVAILABLE) }) { folder, _ ->
            val source = folder.URLByAppendingPathComponent(picked.fileName) ?: error("파일을 찾을 수 없습니다.")
            NSFileManager.defaultManager.createDirectoryAtPath(
                stagingDir,
                withIntermediateDirectories = true,
                attributes = null,
                error = null,
            )
            val targetPath = "$stagingDir/${picked.fileName}"
            memScoped {
                val coordinatorError = alloc<ObjCObjectVar<NSError?>>()
                var copied = false
                NSFileCoordinator(filePresenter = null).coordinateReadingItemAtURL(
                    url = source,
                    options = 0u,
                    error = coordinatorError.ptr,
                ) { url ->
                    copied = url != null &&
                        NSFileManager.defaultManager.copyItemAtURL(url, toURL = NSURL.fileURLWithPath(targetPath), error = null)
                }
                if (!copied) error(coordinatorError.value?.localizedDescription ?: "파일을 복사할 수 없습니다.")
            }
            targetPath
        }
    }

    private suspend fun importByMoving(sourcePath: String): CopiedAudioDto {
        val ext = audioExtOf(sourcePath)
        val fileName = NSUUID().UUIDString()
        val fileNameWithExt = "$fileName.$ext"
        val targetPath = audioDir() + "/$fileNameWithExt"

        if (!NSFileManager.defaultManager.moveItemAtPath(sourcePath, toPath = targetPath, error = null)) {
            error("파일을 저장할 수 없습니다.")
        }
        return try {
            // 대용량 WAV 도 힙에 통째로 올리지 않도록 매핑해서 해시한다.
            val data = NSData.dataWithContentsOfFile(targetPath, options = NSDataReadingMappedIfSafe, error = null)
                ?: error("파일을 읽을 수 없습니다.")

            val metadata = readAudioMetadata(targetPath, fileName)
            CopiedAudioDto(
                fileNameWithExt = fileNameWithExt,
                sha256Hex = data.sha256Hex(),
                // 저장용 이름(UUID)이 아니라 원본 파일명으로 떨어뜨린다.
                title = metadata.title?.takeIf { it.isNotBlank() }
                    ?: sourcePath.substringAfterLast('/').substringBeforeLast('.'),
                artist = metadata.artist,
                durationMs = metadata.durationMs,
                imageFileNameWithExt = metadata.imageFileNameWithExt,
            )
        } catch (e: Throwable) {
            NSFileManager.defaultManager.removeItemAtPath(targetPath, error = null)
            throw e
        }
    }

    override suspend fun saveUploadedAudio(sourceFileFullPath: String, originalFileName: String): Result<CopiedAudioDto> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            val uploadedName = UploadedAudioFileName(originalFileName)
            val fileName = NSUUID().UUIDString()
            val fileNameWithExt = "$fileName.${uploadedName.ext}"
            val targetPath = audioDir() + "/$fileNameWithExt"

            // 복사하면 대용량 WAV 를 한 번 더 쓰게 되어 백그라운드 유예 안에 끝내기 어렵다.
            if (!NSFileManager.defaultManager.moveItemAtPath(sourceFileFullPath, toPath = targetPath, error = null)) {
                error("파일을 저장할 수 없습니다.")
            }
            try {
                // 대용량 WAV 도 힙에 통째로 올리지 않도록 매핑해서 해시한다.
                val data = NSData.dataWithContentsOfFile(targetPath, options = NSDataReadingMappedIfSafe, error = null)
                    ?: error("파일을 읽을 수 없습니다.")

                val metadata = readAudioMetadata(targetPath, fileName)
                CopiedAudioDto(
                    fileNameWithExt = fileNameWithExt,
                    sha256Hex = data.sha256Hex(),
                    title = metadata.title?.takeIf { it.isNotBlank() } ?: uploadedName.fallbackTitle,
                    artist = metadata.artist?.takeIf { it.isNotBlank() },
                    durationMs = metadata.durationMs,
                    imageFileNameWithExt = metadata.imageFileNameWithExt,
                )
            } catch (e: Throwable) {
                NSFileManager.defaultManager.removeItemAtPath(targetPath, error = null)
                throw e
            }
        }
    }

    override suspend fun exportAudioToPublicStorage(
        sourceAudioFileFullPath: String,
        title: String,
        artist: String?,
        targetList: List<AudioExportTarget>,
    ): Result<ExportedAudioDto> = unsupported()

    // iOS 는 기기 원본을 가리키지 않고 복사로만 들인다.
    override suspend fun listDeviceAudio(): Result<List<DeviceAudioFileDto>> = unsupported()

    override suspend fun resolveDeviceAudioUri(contentUriString: String): Result<String?> = Result.success(null)

    override suspend fun readDeviceAudio(uri: String): Result<DeviceAudioMetadataDto> = unsupported()

    override suspend fun canReadDeviceAudio(uri: String): Boolean = false

    override suspend fun extractDeviceAudioImage(uri: String): Result<String?> = unsupported()

    override suspend fun computeSha256(location: String): Result<String> = unsupported()

    override suspend fun exportAudioToMusicFolder(sourceAudioFileFullPath: String, title: String, artist: String?): Result<String> = unsupported()

    // 사진 앱은 파일 이름을 보여 주지 않고 형식은 데이터에서 읽는다.
    override suspend fun saveImageToGallery(
        imageData: ByteArray,
        fileNameWithExt: String,
        mimeType: String,
    ): Result<Unit> = suspendRunCatching { addToPhotoLibrary(imageData.toNSData()) }

    override suspend fun getAudioFileExt(location: String): Result<String> =
        Result.success(location.substringAfterLast('/').substringAfterLast('.', ""))

    override suspend fun getFileSizeBytes(fileFullPath: String) = core.getFileSizeBytes(fileFullPath)

    override suspend fun getImageFileInfo(fileFullPath: String) = core.getImageFileInfo(fileFullPath)

    override suspend fun deleteFileAtFullPath(fileFullPath: String) = core.deleteFileAtFullPath(fileFullPath)

    override suspend fun listAudioAndImageFileFullPaths() = core.listAudioAndImageFileFullPaths()

    override fun clearDiskCache(): Result<Unit> = runCatching { }

    override suspend fun appendAppLog(date: String, line: String) = core.appendAppLog(date, line)

    override suspend fun fetchAppLogDateList() = core.fetchAppLogDateList()

    override suspend fun fetchAppLogLineList(date: String) = core.fetchAppLogLineList(date)

    override suspend fun fetchAppLogFileFullPaths() = core.fetchAppLogFileFullPaths()

    private fun audioDir(): String = core.audioDir().toString()

    private fun imageDir(): String = core.imageDir().toString()

    /** 실패는 전부 "없음" 으로 떨어뜨린다. 메타데이터가 없다고 들여오기를 막지 않는다. */
    private suspend fun readAudioMetadata(fileFullPath: String, imageFileName: String): AudioMetadata {
        val asset = AVURLAsset(uRL = NSURL.fileURLWithPath(fileFullPath), options = null)

        val durationMs = asset.duration.toMillisOrNull()

        var title: String? = null
        var artist: String? = null
        var artwork: NSData? = null

        asset.commonMetadata.filterIsInstance<AVMetadataItem>().forEach { item ->
            when (item.commonKey) {
                AVMetadataCommonKeyTitle -> title = item.stringValue
                AVMetadataCommonKeyArtist -> artist = item.stringValue
                AVMetadataCommonKeyArtwork -> artwork = item.dataValue
            }
        }

        val imageFileNameWithExt = artwork?.toByteArray()?.let { bytes ->
            saveImageWithCompression(bytes, imageFileName).getOrNull()?.let { ext -> "$imageFileName.$ext" }
        }

        return AudioMetadata(title, artist, durationMs, imageFileNameWithExt)
    }

    private data class AudioMetadata(
        val title: String? = null,
        val artist: String? = null,
        val durationMs: Long? = null,
        val imageFileNameWithExt: String? = null,
    )

    override suspend fun saveEncodedImage(imageData: ByteArray, fileName: String, ext: String) =
        core.saveEncodedImage(imageData, fileName, ext)

    override suspend fun copyImageFile(sourceFileNameWithExt: String, targetFileName: String) =
        core.copyImageFile(sourceFileNameWithExt, targetFileName)

    private fun <T> unsupported(): Result<T> = Result.failure(
        UnsupportedOperationException("iOS에서는 이번 범위에서 지원하지 않는 파일 작업입니다.")
    )
}

@OptIn(ExperimentalForeignApi::class)
private object IosAppDirectories : AppDirectories {
    override fun audio() = documents() / "audios"
    override fun image() = documents() / "images"
    override fun lyric() = documents() / AppDirectories.LYRIC_DIR_NAME
    override fun log() = documents() / AppDirectories.LOG_DIR_NAME
    override fun migrationStaging() = documents() / AppDirectories.MIGRATION_STAGING_DIR_NAME
    override fun melodyMaterial() = documents() / AppDirectories.MELODY_MATERIAL_DIR_NAME
    override fun installId() = documents() / BackupFiles.INSTALL_ID_DIR_NAME

    private fun documents(): Path {
        val url: NSURL = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        ) ?: error("Document directory is unavailable")
        return (url.path ?: error("Document directory path is unavailable")).toPath()
    }
}

/** `file://` 주소든 그냥 경로든 로컬 파일 경로로 바꾼다. 둘 다 호출부에서 들어온다. */
private fun String.toLocalFilePath(): String? =
    if (startsWith("file://")) NSURL.URLWithString(this)?.path else takeIf { it.startsWith("/") }

@OptIn(ExperimentalForeignApi::class)
private fun NSData.sha256Hex(): String = memScoped {
    val digest = allocArray<UByteVar>(CC_SHA256_DIGEST_LENGTH)
    CC_SHA256(bytes, length.convert(), digest)
    (0 until CC_SHA256_DIGEST_LENGTH).joinToString("") { index ->
        digest[index].toInt().toString(16).padStart(2, '0')
    }
}

/** `UIImage(data:)` 는 원본을 다 펴 OOM 이 나므로 ImageIO 로 줄여 바로 디코딩한다. */
@OptIn(ExperimentalForeignApi::class)
private fun decodeDownsampled(imageData: ByteArray): UIImage? {
    val cfData = CFBridgingRetain(imageData.toNSData())
    val source = CGImageSourceCreateWithData(cfData as CFDataRef?, null)
    var cfOptions: CFTypeRef? = null
    try {
        if (source == null) return null
        val properties = CFBridgingRelease(CGImageSourceCopyPropertiesAtIndex(source, 0u, null)) as? NSDictionary
            ?: return null
        val width = (properties.objectForKey(CFBridgingRelease(CFRetain(kCGImagePropertyPixelWidth))) as? NSNumber)
            ?.intValue ?: return null
        val height = (properties.objectForKey(CFBridgingRelease(CFRetain(kCGImagePropertyPixelHeight))) as? NSNumber)
            ?.intValue ?: return null

        val options = mapOf<Any?, Any?>(
            CFBridgingRelease(CFRetain(kCGImageSourceCreateThumbnailFromImageAlways)) to true,
            CFBridgingRelease(CFRetain(kCGImageSourceCreateThumbnailWithTransform)) to true,
            CFBridgingRelease(CFRetain(kCGImageSourceThumbnailMaxPixelSize)) to
                NSNumber(int = ImageDownsample.targetLongSide(width, height)),
        )
        cfOptions = CFBridgingRetain(options)
        val cgImage = CGImageSourceCreateThumbnailAtIndex(source, 0u, cfOptions as CFDictionaryRef?) ?: return null
        return UIImage.imageWithCGImage(cgImage).also { CGImageRelease(cgImage) }
    } finally {
        cfOptions?.let { CFRelease(it) }
        source?.let { CFRelease(it) }
        cfData?.let { CFRelease(it) }
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    if (size == 0) return ByteArray(0)
    val source = bytes?.reinterpret<ByteVar>() ?: return ByteArray(0)
    return ByteArray(size) { index -> source[index] }
}

/** 빈 배열은 `addressOf(0)` 이 터지므로 따로 막는다. */
@OptIn(ExperimentalForeignApi::class)
internal fun ByteArray.toNSData(): NSData {
    if (isEmpty()) return NSData()
    return usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
    }
}
