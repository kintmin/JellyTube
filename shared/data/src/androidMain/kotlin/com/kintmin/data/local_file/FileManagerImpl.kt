package com.kintmin.data.local_file

import com.kintmin.domain.edition.rule.EditionFeatures
import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.kintmin.data.local_file.backup.BackupFiles
import com.kintmin.data.local_file.model.CopiedAudioDto
import com.kintmin.data.local_file.model.DeviceAudioFileDto
import com.kintmin.data.local_file.model.DeviceAudioMetadataDto
import com.kintmin.data.local_file.model.ExportedAudioDto
import com.kintmin.domain.audio_media.model.AudioExportTarget
import com.kintmin.domain.common.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Path
import okio.Path.Companion.toOkioPath
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID

internal class FileManagerImpl(
    private val appContext: Context,
) : FileManager {

    private companion object {

        const val EXPORT_DIR_NAME = EditionFeatures.APP_NAME

        /**
         * 내보낼 파일명 base의 최대 바이트.
         *
         * ext4/FAT의 파일명 상한은 글자수가 아니라 255바이트다. 한글 한 글자가 UTF-8 3바이트라
         * 글자수로 제한하면 상한을 못 막는다. 확장자와 동명이곡 접미사 여유를 두고 150으로 잡는다.
         */
        const val MAX_EXPORT_FILE_NAME_BYTES = 150

        /** 동명이곡 접미사 " (n)" 탐색 상한. */
        const val MAX_EXPORT_NAME_CONFLICT_RETRY = 99

        /** FAT/exFAT과 MediaProvider가 파일명에서 거부하는 문자 + 제어문자. */
        val INVALID_FILE_NAME_CHAR_REGEX = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
        val WHITESPACE_REGEX = Regex("\\s+")
    }

    private val core = FileManagerCore(AndroidAppDirectories(appContext))

    override fun getFileNameWithExt(fileFullPath: String) = core.getFileNameWithExt(fileFullPath)

    override fun getAudioDownloadBasePath(fileName: String) = core.getAudioDownloadBasePath(fileName)

    override fun getAudioFileFullPath(fileNameWithExt: String) = core.getAudioFileFullPath(fileNameWithExt)

    override fun getImageFileFullPath(fileNameWithExt: String) = core.getImageFileFullPath(fileNameWithExt)

    override fun getLyricFileFullPath(fileNameWithExt: String) = core.getLyricFileFullPath(fileNameWithExt)

    // 음원 디렉터리와 볼륨이 달라 옮기기는 복사로 떨어진다.
    override fun getMigrationStagingDirPath() = core.getMigrationStagingDirPath()

    override fun getInstallIdDirPath() = core.getInstallIdDirPath()

    override suspend fun saveImageWithCompression(imageData: ByteArray, fileName: String) =
        suspendRunCatching {
            withContext(Dispatchers.IO) {
                // 카메라 원본을 그대로 펴면 수십~수백 MB 라 OOM 이 난다.
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(imageData, 0, imageData.size, bounds)
                val sampleSize = ImageDownsample.sampleSize(bounds.outWidth, bounds.outHeight)
                val bitmap = BitmapFactory.decodeByteArray(
                    imageData, 0, imageData.size,
                    BitmapFactory.Options().apply { inSampleSize = sampleSize },
                ) ?: error("이미지를 해석할 수 없습니다.")

                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }

                val outputFile = imageDir().resolve("$fileName.webp")
                FileOutputStream(outputFile).use { outputStream ->
                    bitmap.compress(format, 60, outputStream)
                }

                "webp"
            }
        }

    override suspend fun saveEncodedImage(imageData: ByteArray, fileName: String, ext: String) =
        core.saveEncodedImage(imageData, fileName, ext)

    override suspend fun copyImageFile(sourceFileNameWithExt: String, targetFileName: String) =
        core.copyImageFile(sourceFileNameWithExt, targetFileName)

    override suspend fun saveLyrics(text: String, fileName: String, synced: Boolean) = core.saveLyrics(text, fileName, synced)

    override suspend fun fetchLyrics(fileNameWithExt: String) = core.fetchLyrics(fileNameWithExt)

    override suspend fun copyAudioFromContentUri(contentUriString: String): Result<CopiedAudioDto> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            val uri = contentUriString.toUri()
            val contentResolver = appContext.contentResolver

            val (displayName, mimeType) = queryNameAndMime(uri)

            val targetExt = resolveAudioExt(mimeType, displayName)
            val fileName = UUID.randomUUID().toString()
            val fileNameWithExt = "$fileName.$targetExt"
            val targetFile = audioDir().resolve(fileNameWithExt)

            val digest = MessageDigest.getInstance("SHA-256")
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        digest.update(buffer, 0, bytesRead)
                    }
                }
            } ?: throw Exception("content URI를 열 수 없습니다: $contentUriString")

            val sha256Hex = digest.digest().joinToString("") { "%02x".format(it) }

            val metadata = extractAudioMetadata(targetFile.absolutePath, fileName)

            CopiedAudioDto(
                fileNameWithExt = fileNameWithExt,
                sha256Hex = sha256Hex,
                title = metadata.title?.takeIf { it.isNotBlank() } ?: displayName?.substringBeforeLast("."),
                artist = metadata.artist?.takeIf { it.isNotBlank() },
                durationMs = metadata.durationMs,
                imageFileNameWithExt = metadata.imageFileNameWithExt,
            )
        }
    }

    override suspend fun getAudioTitle(contentUriString: String): Result<String> = suspendRunCatching {
        withContext(Dispatchers.IO) { queryNameAndMime(contentUriString.toUri()).first.orEmpty().substringBeforeLast(".") }
    }

    override suspend fun copyMelodyMaterial(contentUriString: String): Result<String> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            val uri = contentUriString.toUri()
            val (displayName, mimeType) = queryNameAndMime(uri)
            val fileNameWithExt = "${UUID.randomUUID()}.${resolveAudioExt(mimeType, displayName)}"
            val target = File(getMelodyMaterialFullPath(fileNameWithExt).getOrThrow())
            try {
                val input = appContext.contentResolver.openInputStream(uri) ?: throw Exception("content URI를 열 수 없습니다: $contentUriString")
                input.use { source -> target.outputStream().use { source.copyTo(it) } }
            } catch (e: Exception) {
                target.delete()
                throw e
            }
            fileNameWithExt
        }
    }

    override fun getMelodyMaterialFullPath(fileNameWithExt: String) = core.getMelodyMaterialFullPath(fileNameWithExt)

    override suspend fun listMelodyMaterialFullPaths() = core.listMelodyMaterialFullPaths()

    private fun queryNameAndMime(uri: Uri): Pair<String?, String?> =
        appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, MediaStore.MediaColumns.MIME_TYPE),
            null, null, null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                name to mime
            } else null to null
        } ?: (null to null)

    override suspend fun saveUploadedAudio(sourceFileFullPath: String, originalFileName: String): Result<CopiedAudioDto> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            val uploadedName = UploadedAudioFileName(originalFileName)
            val fileName = UUID.randomUUID().toString()
            val fileNameWithExt = "$fileName.${uploadedName.ext}"
            val targetFile = audioDir().resolve(fileNameWithExt)

            // 대용량 파일도 메모리에 올리지 않는다.
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(File(sourceFileFullPath)).use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        digest.update(buffer, 0, bytesRead)
                    }
                }
            }
            val sha256Hex = digest.digest().joinToString("") { "%02x".format(it) }

            val metadata = extractAudioMetadata(targetFile.absolutePath, fileName)

            CopiedAudioDto(
                fileNameWithExt = fileNameWithExt,
                sha256Hex = sha256Hex,
                title = metadata.title?.takeIf { it.isNotBlank() } ?: uploadedName.fallbackTitle,
                artist = metadata.artist?.takeIf { it.isNotBlank() },
                durationMs = metadata.durationMs,
                imageFileNameWithExt = metadata.imageFileNameWithExt,
            )
        }
    }

    private suspend fun extractAudioMetadata(location: String, imageFileName: String): AudioMetadata {
        val retriever = MediaMetadataRetriever()
        return suspendRunCatching {
            retriever.setAudioSource(appContext, location)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            val imageFileNameWithExt = retriever.embeddedPicture?.let { imageData ->
                saveImageWithCompression(imageData, imageFileName).getOrNull()?.let { ext ->
                    "$imageFileName.$ext"
                }
            }
            AudioMetadata(title, artist, durationMs, imageFileNameWithExt)
        }.getOrElse {
            AudioMetadata()
        }.also {
            retriever.release()
        }
    }

    private data class AudioMetadata(
        val title: String? = null,
        val artist: String? = null,
        val durationMs: Long? = null,
        val imageFileNameWithExt: String? = null,
    )

    /**
     * 외부 공유/파일선택기로 들어온 content URI 오디오를 저장할 실제 확장자를 결정한다.
     *
     * content URI는 임의의 외부 ContentProvider가 만든 것이라 displayName(OpenableColumns.DISPLAY_NAME)에
     * 확장자가 포함된다는 보장이 없다(값 자체가 없거나 "audio"처럼 확장자 없는 이름일 수 있다). 이때 파일을
     * 잘못된 확장자로 저장하면 확장자를 신뢰하는 iOS(AVFoundation)/파일공유 대상에서 재생이 실패한다.
     * 그래서 형식의 authoritative 소스인 MIME 타입을 우선 사용하고, 없으면 displayName의 확장자,
     * 그것도 없으면 mp3로 폴백한다.
     *
     * 주의: 아래 MIME 표는 흔한 타입만 담은 부분 목록이라 모든 코덱을 커버하지 못한다. 표에 없는 MIME은
     * displayName의 확장자로 처리되고, displayName에도 확장자가 없으면 mp3로 폴백된다 — 이 마지막 경우엔
     * 확장자가 틀릴 수 있으므로, 특정 코덱이 실제로 문제되면 그 MIME을 표에 한 줄 추가한다.
     * 목록 참고: https://www.iana.org/assignments/media-types/media-types.xhtml
     *
     * 표의 키는 IANA 정식 등록명이 아니라 Android provider가 현실에서 실제로 내보내는 값 기준이다. 그래서
     * 정식 등록 전 관례였던 x- 변형(audio/x-flac 등, RFC 6648에서 deprecated지만 여전히 통용)도 함께 매칭한다.
     */
    private fun resolveAudioExt(mimeType: String?, displayName: String?): String {
        val fromMime = when (mimeType) {
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
            "audio/flac", "audio/x-flac" -> "flac"
            "audio/ogg", "audio/vorbis", "audio/x-ogg" -> "ogg"
            "audio/opus" -> "opus"
            "audio/webm" -> "webm"
            "audio/mp4", "audio/x-m4a", "audio/m4a" -> "m4a"
            "audio/aac", "audio/x-aac" -> "aac"
            "audio/x-ms-wma", "audio/wma" -> "wma"
            "audio/aiff", "audio/x-aiff" -> "aiff"
            else -> null
        }
        if (fromMime != null) return fromMime

        return displayName?.substringAfterLast(".", "")?.ifBlank { null } ?: "mp3"
    }

    // Android 는 고른 폴더를 복사하지 않고 MediaStore 의 기기 폴더로 등록한다.
    override suspend fun listPickedFolderAudio(folderId: String): Result<List<String>> =
        Result.failure(UnsupportedOperationException("Android 는 기기 폴더로 등록합니다."))

    override suspend fun listDeviceAudio(): Result<List<DeviceAudioFileDto>> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            val collection = deviceAudioCollection()
            val folderColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.RELATIVE_PATH
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Audio.Media.DATA
            }
            val volumeColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Audio.Media.VOLUME_NAME else folderColumn
            // 31 부터 Recordings 폴더의 녹음은 IS_MUSIC 이 아니다.
            val recordingSelection =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) " OR ${MediaStore.Audio.Media.IS_RECORDING} != 0" else ""
            val files = mutableListOf<DeviceAudioFileDto>()
            appContext.contentResolver.query(
                collection,
                arrayOf(MediaStore.Audio.Media._ID, folderColumn, volumeColumn),
                // 빼지 않으면 앱이 깐 알림음 폴더가 하나씩 따로 떠서 음악 폴더가 묻힌다.
                "${MediaStore.Audio.Media.IS_MUSIC} != 0$recordingSelection", null, null,
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val raw = cursor.getString(1) ?: continue
                    val folder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        deviceAudioFolderName(volumeName = cursor.getString(2), relativePath = raw)
                    } else {
                        File(raw).parent ?: continue
                    }
                    files += DeviceAudioFileDto(
                        uri = ContentUris.withAppendedId(collection, cursor.getLong(0)).toString(),
                        folder = folder,
                    )
                }
            } ?: throw Exception("기기 음원 목록을 읽을 수 없습니다.")
            files
        }
    }

    override suspend fun resolveDeviceAudioUri(contentUriString: String): Result<String?> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            // 선택기가 준 일시 허가는 MediaStore 주소에도 걸려 조회가 통과하지만, 앱을 다시 켜면 사라져 끊긴 곡이 된다.
            if (!hasDeviceAudioPermission()) return@withContext null
            val uri = contentUriString.toUri()
            val mediaUri = when {
                uri.authority == MediaStore.AUTHORITY -> uri
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                    // 문서 제공자가 MediaStore 에 없는 파일(.nomedia 폴더·SD 카드 일부)을 주면 던진다.
                    runCatching { MediaStore.getMediaUri(appContext, uri) }.getOrNull()
                else -> null
            } ?: return@withContext null
            // 파일 테이블 URI 로 올 수도 있어 음원 URI 로 맞춘다. 같은 파일이 한 문자열로만 저장돼야 한다.
            val id = runCatching { ContentUris.parseId(mediaUri) }.getOrNull()?.takeIf { it >= 0 } ?: return@withContext null
            val audioUri = ContentUris.withAppendedId(deviceAudioCollection(), id)
            val exists = appContext.contentResolver.query(
                audioUri, arrayOf(MediaStore.Audio.Media._ID), null, null, null,
            )?.use { it.moveToFirst() } ?: false
            if (exists) audioUri.toString() else null
        }
    }

    private fun hasDeviceAudioPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
    }

    override suspend fun readDeviceAudio(uri: String): Result<DeviceAudioMetadataDto> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            val contentUri = uri.toUri()
            val displayName = appContext.contentResolver.query(
                contentUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null,
            )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

            val sha256Hex = sha256Hex(uri)
            val metadata = extractAudioMetadata(uri, UUID.randomUUID().toString())
            DeviceAudioMetadataDto(
                sha256Hex = sha256Hex,
                title = metadata.title?.takeIf { it.isNotBlank() } ?: displayName?.substringBeforeLast("."),
                artist = metadata.artist?.takeIf { it.isNotBlank() },
                durationMs = metadata.durationMs,
                imageFileNameWithExt = metadata.imageFileNameWithExt,
            )
        }
    }

    override suspend fun extractDeviceAudioImage(uri: String): Result<String?> = suspendRunCatching {
        withContext(Dispatchers.IO) { extractAudioMetadata(uri, UUID.randomUUID().toString()).imageFileNameWithExt }
    }

    override suspend fun computeSha256(location: String): Result<String> = suspendRunCatching {
        withContext(Dispatchers.IO) { sha256Hex(location) }
    }

    private fun sha256Hex(location: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = appContext.contentResolver.openInputStream(audioLocationUri(location)) ?: throw Exception("음원을 열 수 없습니다.")
        input.use { stream ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (stream.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    override suspend fun canReadDeviceAudio(uri: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { appContext.contentResolver.openFileDescriptor(uri.toUri(), "r")?.close() != null }
            .getOrDefault(false)
    }

    /** 모든 저장소(SD 카드 포함)를 본다. 내보내기는 기본 저장소에만 쓰므로 [exportCollection] 과 다르다. */
    private fun deviceAudioCollection(): Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

    override suspend fun exportAudioToPublicStorage(
        sourceAudioFileFullPath: String,
        title: String,
        artist: String?,
        targetList: List<AudioExportTarget>,
    ): Result<ExportedAudioDto> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            val dirTypes = targetList.distinct().map(::exportDirType)
            if (dirTypes.isEmpty()) throw Exception("내보낼 용도를 하나 이상 선택해야 합니다.")
            val exported = exportToPublicDirs(sourceAudioFileFullPath, title, artist, dirTypes)
            ExportedAudioDto(
                displayNameWithExt = exported.displayNameWithExt,
                alreadyExported = !exported.insertedAny,
            )
        }
    }

    override suspend fun exportAudioToMusicFolder(
        sourceAudioFileFullPath: String,
        title: String,
        artist: String?,
    ): Result<String> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            val exported = exportToPublicDirs(sourceAudioFileFullPath, title, artist, listOf(Environment.DIRECTORY_MUSIC))
                .itemUris.single()
            // 내보내기는 기본 저장소 컬렉션 주소를 준다. 등록·해석과 같은 문자열이어야 같은 파일로 알아본다.
            ContentUris.withAppendedId(deviceAudioCollection(), ContentUris.parseId(exported)).toString()
        }
    }

    private class ExportSource(val ext: String, val size: Long, val open: () -> InputStream)

    private class ExportedItems(val displayNameWithExt: String, val insertedAny: Boolean, val itemUris: List<Uri>)

    private fun openExportSource(location: String): ExportSource {
        if (!location.startsWith("${ContentResolver.SCHEME_CONTENT}://")) {
            val file = File(location)
            if (!file.isFile) throw Exception("내보낼 음원 파일을 찾을 수 없습니다.")
            return ExportSource(file.extension.ifBlank { "mp3" }, file.length()) { FileInputStream(file) }
        }
        val uri = location.toUri()
        val contentResolver = appContext.contentResolver
        val (displayName, mimeType) = queryNameAndMime(uri)
        val size = contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }?.takeIf { it >= 0 }
            ?: throw Exception("내보낼 음원을 찾을 수 없습니다.")
        return ExportSource(resolveAudioExt(mimeType, displayName), size) {
            contentResolver.openInputStream(uri) ?: throw Exception("내보낼 음원을 열 수 없습니다.")
        }
    }

    private fun exportToPublicDirs(
        sourceLocation: String,
        title: String,
        artist: String?,
        dirTypes: List<String>,
    ): ExportedItems {
        val source = openExportSource(sourceLocation)
        val mimeType = resolveExportMimeType(source.ext)

        // 파일명은 첫 대상 기준으로 한 번만 확정해 모든 대상에 같은 이름을 쓴다.
        // 용도별로 이름이 갈리면 사용자가 목록마다 다른 이름을 보게 된다.
        val displayNameWithExt = ExportFileName.resolve(
            fileNameBase = buildExportFileNameBase(title, artist),
            ext = source.ext,
            sourceSize = source.size,
            existingSizes = findExportedFileSizes(dirTypes.first()),
            maxConflictRetry = MAX_EXPORT_NAME_CONFLICT_RETRY,
        )

        var insertedAny = false
        val itemUris = dirTypes.map { dirType ->
            // 용도별로 따로 검사해서, 일부만 지워진 상태에서도 빠진 것만 채운다.
            findExportedItem(dirType, displayNameWithExt)
                ?.takeIf { it.second == source.size }
                ?.let { return@map it.first }

            insertedAny = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                insertExportedAudio(source, dirType, displayNameWithExt, mimeType)
            } else {
                insertExportedAudioLegacy(source, dirType, displayNameWithExt, mimeType)
            }
        }
        return ExportedItems(displayNameWithExt, insertedAny, itemUris)
    }

    override suspend fun saveImageToGallery(
        imageData: ByteArray,
        fileNameWithExt: String,
        mimeType: String,
    ): Result<Unit> = suspendRunCatching {
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                insertGalleryImage(imageData, fileNameWithExt, mimeType)
            } else {
                insertGalleryImageLegacy(imageData, fileNameWithExt, mimeType)
            }
        }
    }

    private fun insertGalleryImage(imageData: ByteArray, fileNameWithExt: String, mimeType: String) {
        val contentResolver = appContext.contentResolver
        val pendingValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileNameWithExt)
            put(MediaStore.Images.Media.RELATIVE_PATH, exportRelativePath(Environment.DIRECTORY_PICTURES))
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val itemUri = contentResolver.insert(
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            pendingValues,
        ) ?: error("갤러리에 항목을 만들 수 없습니다.")

        runCatching {
            contentResolver.openOutputStream(itemUri, "w")?.use { it.write(imageData) }
                ?: error("갤러리 파일을 열 수 없습니다.")
            contentResolver.update(
                itemUri,
                ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                null,
                null,
            )
        }.onFailure { throwable ->
            runCatching { contentResolver.delete(itemUri, null, null) }
            throw throwable
        }
    }

    /** API 28 이하. WRITE_EXTERNAL_STORAGE 런타임 권한이 필요하다. */
    @Suppress("DEPRECATION")
    private fun insertGalleryImageLegacy(imageData: ByteArray, fileNameWithExt: String, mimeType: String) {
        val targetDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            .resolve(EXPORT_DIR_NAME)
        if (!targetDir.exists() && !targetDir.mkdirs()) error("사진 폴더를 만들 수 없습니다.")

        val targetFile = targetDir.resolve(fileNameWithExt)
        targetFile.writeBytes(imageData)
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DATA, targetFile.absolutePath)
            put(MediaStore.Images.Media.DISPLAY_NAME, fileNameWithExt)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
        }
        appContext.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("갤러리에 등록할 수 없습니다.")
    }

    private fun exportDirType(target: AudioExportTarget): String = when (target) {
        AudioExportTarget.ALARM -> Environment.DIRECTORY_ALARMS
        AudioExportTarget.NOTIFICATION -> Environment.DIRECTORY_NOTIFICATIONS
        AudioExportTarget.RINGTONE -> Environment.DIRECTORY_RINGTONES
    }

    private fun exportRelativePath(dirType: String): String = "$dirType/$EXPORT_DIR_NAME/"

    private fun exportCollection(): Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

    /**
     * TITLE/ARTIST/DURATION과 IS_MUSIC/IS_ALARM/IS_NOTIFICATION/IS_RINGTONE은 모두 readOnly
     * 컬럼이라 넣어도 MediaProvider가 버린다. 앞의 셋은 파일 태그에서, 뒤의 넷은 파일이 놓인
     * 경로에서 재계산되므로 여기서 제어할 수 있는 것은 DISPLAY_NAME과 RELATIVE_PATH뿐이다.
     * IS_PENDING을 0으로 내리는 시점에 그 스캔이 돌아서 MediaScannerConnection 호출도 필요 없다.
     */
    private fun insertExportedAudio(
        source: ExportSource,
        dirType: String,
        displayNameWithExt: String,
        mimeType: String?,
    ): Uri {
        val contentResolver = appContext.contentResolver
        val pendingValues = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, displayNameWithExt)
            put(MediaStore.Audio.Media.RELATIVE_PATH, exportRelativePath(dirType))
            mimeType?.let { put(MediaStore.Audio.Media.MIME_TYPE, it) }
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }

        val itemUri = contentResolver.insert(exportCollection(), pendingValues)
            ?: throw Exception("공용 저장소에 항목을 만들 수 없습니다: ${exportRelativePath(dirType)}$displayNameWithExt")

        runCatching {
            contentResolver.openOutputStream(itemUri, "w")?.use { output ->
                source.open().use { input -> input.copyTo(output) }
            } ?: throw Exception("공용 저장소 파일을 열 수 없습니다.")
        }.onFailure { throwable ->
            // IS_PENDING으로 남은 항목은 사용자에게 0바이트 파일로 보이고 다음 중복 판정도 망친다.
            runCatching { contentResolver.delete(itemUri, null, null) }
            throw throwable
        }

        contentResolver.update(
            itemUri,
            ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) },
            null,
            null,
        )
        return itemUri
    }

    /**
     * API 28 이하 경로. RELATIVE_PATH/IS_PENDING이 없으므로 공용 디렉토리에 직접 쓰고 DATA로 등록한다.
     * WRITE_EXTERNAL_STORAGE 런타임 권한이 필요하다(manifest에 maxSdkVersion="28"로 선언돼 있다).
     */
    @Suppress("DEPRECATION")
    private fun insertExportedAudioLegacy(
        source: ExportSource,
        dirType: String,
        displayNameWithExt: String,
        mimeType: String?,
    ): Uri {
        val targetDir = Environment.getExternalStoragePublicDirectory(dirType).resolve(EXPORT_DIR_NAME)
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            throw Exception("공용 저장소 디렉토리를 만들 수 없습니다: ${targetDir.absolutePath}")
        }
        val targetFile = targetDir.resolve(displayNameWithExt)

        source.open().use { input ->
            FileOutputStream(targetFile).use { output -> input.copyTo(output) }
        }

        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DATA, targetFile.absolutePath)
            put(MediaStore.Audio.Media.DISPLAY_NAME, displayNameWithExt)
            mimeType?.let { put(MediaStore.Audio.Media.MIME_TYPE, it) }
            // 28 이하에선 이 컬럼들이 실제로 먹는다. 29+와 동작을 맞추기 위해 복사한 디렉토리에
            // 대응하는 플래그만 1로 넣는다 — 전부 1로 넣으면 음악 앱에 같은 곡이 여러 번 뜬다.
            put(MediaStore.Audio.Media.IS_MUSIC, if (dirType == Environment.DIRECTORY_MUSIC) 1 else 0)
            put(MediaStore.Audio.Media.IS_ALARM, if (dirType == Environment.DIRECTORY_ALARMS) 1 else 0)
            put(MediaStore.Audio.Media.IS_NOTIFICATION, if (dirType == Environment.DIRECTORY_NOTIFICATIONS) 1 else 0)
            put(MediaStore.Audio.Media.IS_RINGTONE, if (dirType == Environment.DIRECTORY_RINGTONES) 1 else 0)
        }

        return appContext.contentResolver.insert(exportCollection(), values)
            ?: throw Exception("MediaStore에 항목을 등록할 수 없습니다: ${targetFile.absolutePath}")
    }

    /**
     * 공용 저장소에 쓸 파일명 base를 만든다.
     *
     * 디스크 파일명이 UUID라 쓸 수 없고, MediaStore TITLE이 readOnly라서 파일 태그가 없으면
     * 목록 표시명이 파일명에서 파생된다. 즉 알람음/벨소리 목록에 보일 이름을 여기서 결정한다.
     */
    private fun buildExportFileNameBase(title: String, artist: String?): String {
        val raw = listOfNotNull(
            artist?.trim()?.takeIf { it.isNotBlank() },
            title.trim().takeIf { it.isNotBlank() },
        ).joinToString(" - ")

        return raw
            .replace(INVALID_FILE_NAME_CHAR_REGEX, "_")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
            .takeUtf8Bytes(MAX_EXPORT_FILE_NAME_BYTES)
            .trim()
            .trimEnd('.') // 끝 점은 일부 파일시스템과 탐색기에서 잘린다
            .ifBlank { EXPORT_DIR_NAME } // 제목·아티스트가 모두 비어있는 비정상 데이터 방어
    }

    /** UTF-8 바이트 기준 절단. 멀티바이트 문자 중간에서 자르지 않도록 연속 바이트 경계를 뒤로 물린다. */
    private fun String.takeUtf8Bytes(maxBytes: Int): String {
        val bytes = toByteArray(Charsets.UTF_8)
        if (bytes.size <= maxBytes) return this

        var end = maxBytes
        while (end > 0 && (bytes[end].toInt() and 0xC0) == 0x80) end--
        return String(bytes, 0, end, Charsets.UTF_8)
    }

    /**
     * 대상 디렉토리에서 보이는 항목의 이름별 크기. 기기 저장 여부를 DB에 기록하지 않으므로
     * MediaStore 자체가 진실의 원천이다 — 사용자가 파일 관리자로 지우면 다시 내보내진다.
     *
     * API 29+ 는 읽기 권한을 두지 않아 이 설치가 넣은 항목만 보인다. 재설치 전에 넣은 파일은
     * 알아보지 못해 처음 한 번은 번호 붙은 사본이 생긴다.
     */
    private fun findExportedFileSizes(dirType: String): Map<String, Long> {
        val sizes = mutableMapOf<String, Long>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appContext.contentResolver.query(
                exportCollection(),
                arrayOf(MediaStore.Audio.Media.DISPLAY_NAME, MediaStore.Audio.Media.SIZE),
                "${MediaStore.Audio.Media.RELATIVE_PATH}=?",
                arrayOf(exportRelativePath(dirType)),
                null,
            )?.use { cursor ->
                while (cursor.moveToNext()) sizes[cursor.getString(0)] = cursor.getLong(1)
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(dirType).resolve(EXPORT_DIR_NAME)
            appContext.contentResolver.query(
                exportCollection(),
                arrayOf(MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.SIZE),
                "${MediaStore.Audio.Media.DATA} LIKE ?",
                arrayOf("${dir.absolutePath}/%"),
                null,
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val file = File(cursor.getString(0))
                    // LIKE 는 하위 폴더까지 잡고 경로의 _ 를 아무 글자로 읽으므로 부모로 다시 거른다.
                    if (file.parentFile == dir) sizes[file.name] = cursor.getLong(1)
                }
            }
        }
        return sizes
    }

    /** 대상 디렉토리에 같은 이름의 항목이 있으면 그 크기를, 없으면 null을 돌려준다. */
    private fun findExportedItem(dirType: String, displayNameWithExt: String): Pair<Uri, Long>? {
        val selection: String
        val selectionArgs: Array<String>

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selection = "${MediaStore.Audio.Media.RELATIVE_PATH}=? AND ${MediaStore.Audio.Media.DISPLAY_NAME}=?"
            selectionArgs = arrayOf(exportRelativePath(dirType), displayNameWithExt)
        } else {
            @Suppress("DEPRECATION")
            val fullPath = Environment.getExternalStoragePublicDirectory(dirType)
                .resolve(EXPORT_DIR_NAME)
                .resolve(displayNameWithExt)
                .absolutePath
            selection = "${MediaStore.Audio.Media.DATA}=?"
            selectionArgs = arrayOf(fullPath)
        }

        return appContext.contentResolver.query(
            exportCollection(),
            arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.SIZE),
            selection,
            selectionArgs,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) ContentUris.withAppendedId(exportCollection(), cursor.getLong(0)) to cursor.getLong(1) else null
        }
    }

    /**
     * 공용 저장소 내보내기에 쓸 MIME 타입. [resolveAudioExt] 표의 역방향이다.
     *
     * 표에 없는 확장자는 null을 반환해 MIME_TYPE 컬럼을 생략한다 — 틀린 MIME을 박으면 확장자를
     * 신뢰하는 재생기에서 문제가 되는데, 생략하면 MediaProvider가 파일명 확장자로 알아서 채운다.
     */
    private fun resolveExportMimeType(ext: String): String? = when (ext.lowercase()) {
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "flac" -> "audio/flac"
        "ogg" -> "audio/ogg"
        "opus" -> "audio/opus"
        "webm" -> "audio/webm"
        "m4a" -> "audio/mp4"
        "aac" -> "audio/aac"
        "wma" -> "audio/x-ms-wma"
        "aiff" -> "audio/aiff"
        else -> null
    }

    override suspend fun getAudioFileExt(location: String): Result<String> = suspendRunCatching {
        if (!location.startsWith("${ContentResolver.SCHEME_CONTENT}://")) {
            return@suspendRunCatching location.substringAfterLast('/').substringAfterLast('.', "")
        }
        withContext(Dispatchers.IO) {
            val (displayName, mimeType) = queryNameAndMime(location.toUri())
            resolveAudioExt(mimeType, displayName)
        }
    }

    override suspend fun getFileSizeBytes(fileFullPath: String): Result<Long> {
        if (!fileFullPath.startsWith("${ContentResolver.SCHEME_CONTENT}://")) return core.getFileSizeBytes(fileFullPath)
        return suspendRunCatching {
            withContext(Dispatchers.IO) {
                appContext.contentResolver.openAssetFileDescriptor(fileFullPath.toUri(), "r")?.use { it.length }
                    ?.takeIf { it >= 0 }
                    ?: throw Exception("파일 용량을 읽을 수 없습니다.")
            }
        }
    }

    override suspend fun getImageFileInfo(fileFullPath: String) = core.getImageFileInfo(fileFullPath)

    override suspend fun deleteFileAtFullPath(fileFullPath: String) = core.deleteFileAtFullPath(fileFullPath)

    override suspend fun listAudioAndImageFileFullPaths() = core.listAudioAndImageFileFullPaths()

    override fun clearDiskCache(): Result<Unit> = runCatching {
        appContext.cacheDir.deleteRecursively()
    }

    override suspend fun appendAppLog(date: String, line: String) = core.appendAppLog(date, line)

    override suspend fun fetchAppLogDateList() = core.fetchAppLogDateList()

    override suspend fun fetchAppLogLineList(date: String) = core.fetchAppLogLineList(date)

    override suspend fun fetchAppLogFileFullPaths() = core.fetchAppLogFileFullPaths()

    private fun audioDir(): File = core.audioDir().toFile()

    private fun imageDir(): File = core.imageDir().toFile()
}

private class AndroidAppDirectories(private val context: Context) : AppDirectories {
    override fun audio() = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC).required()
    override fun image() = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES).required()
    override fun lyric() = context.filesDir.resolve(AppDirectories.LYRIC_DIR_NAME).toOkioPath()
    override fun log() = context.filesDir.resolve(AppDirectories.LOG_DIR_NAME).toOkioPath()
    override fun migrationStaging() = context.getExternalFilesDir(null).required() / AppDirectories.MIGRATION_STAGING_DIR_NAME
    override fun melodyMaterial() = context.getExternalFilesDir(null).required() / AppDirectories.MELODY_MATERIAL_DIR_NAME
    override fun installId() = context.filesDir.resolve(BackupFiles.INSTALL_ID_DIR_NAME).toOkioPath()

    // 외부 저장소를 쓸 수 없으면 null 이다.
    private fun File?.required(): Path = (this ?: throw Exception("디렉토리를 찾을 수 없습니다.")).toOkioPath()
}
