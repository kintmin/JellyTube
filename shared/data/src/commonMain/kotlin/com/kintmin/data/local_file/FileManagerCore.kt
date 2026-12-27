package com.kintmin.data.local_file

import com.kintmin.domain.audio_media.model.ImageFileInfo
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.lyrics.rule.LyricsFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import okio.use

/** 플랫폼이 정하는 것은 디렉터리 자리뿐이다. 없으면 [FileManagerCore] 가 만든다. */
internal interface AppDirectories {
    fun audio(): Path
    fun image(): Path
    fun lyric(): Path
    fun log(): Path
    fun migrationStaging(): Path
    fun installId(): Path
    fun melodyMaterial(): Path

    companion object {
        const val LYRIC_DIR_NAME = "lyrics"
        const val LOG_DIR_NAME = "app_logs"
        const val MIGRATION_STAGING_DIR_NAME = "migration_staging"
        const val MELODY_MATERIAL_DIR_NAME = "melody_materials"
    }
}

internal class FileManagerCore(
    private val directories: AppDirectories,
    private val fileSystem: FileSystem = systemFileSystem,
) {
    // 경로를 조립해 받은 쪽이 거기에 쓰기도 하므로, 자리를 처음 쓸 때 디렉터리를 보장해 둔다.
    private val audio by lazy { directories.audio().ensured() }
    private val image by lazy { directories.image().ensured() }
    private val lyric by lazy { directories.lyric().ensured() }
    private val log by lazy { directories.log().ensured() }

    // 디렉터리를 돌려주는 길은 쓰거나 훑기 직전에만 불린다. 음원·이미지 자리는 외부 저장소라
    // 앱이 사는 동안에도 사라질 수 있어, 여기서 다시 확인해 스스로 되살아나게 한다.
    fun audioDir(): Path = audio.ensured()

    fun imageDir(): Path = image.ensured()

    private fun lyricDir(): Path = lyric.ensured()

    private fun logDir(): Path = log.ensured()

    fun getFileNameWithExt(fileFullPath: String): Result<String> = runCatching { fileFullPath.toPath().name }

    fun getAudioDownloadBasePath(fileName: String): Result<String> = runCatching { (audioDir() / fileName).toString() }

    // 경로를 묻는 길은 곡 수만큼 돈다. 디렉터리 확인을 끼우면 그 수만큼 곱해지므로 조립만 한다.
    fun getAudioFileFullPath(fileNameWithExt: String): Result<String> = runCatching { (audio / fileNameWithExt).toString() }

    fun getImageFileFullPath(fileNameWithExt: String): Result<String> = runCatching { (image / fileNameWithExt).toString() }

    fun getLyricFileFullPath(fileNameWithExt: String): Result<String> = runCatching { (lyric / fileNameWithExt).toString() }

    fun getMigrationStagingDirPath(): Result<String> = runCatching { directories.migrationStaging().ensured().toString() }

    fun getInstallIdDirPath(): Result<String> = runCatching { directories.installId().ensured().toString() }

    fun getMelodyMaterialFullPath(fileNameWithExt: String): Result<String> =
        runCatching { (directories.melodyMaterial().ensured() / fileNameWithExt).toString() }

    suspend fun listMelodyMaterialFullPaths(): Result<List<String>> = io {
        filesIn(directories.melodyMaterial().ensured()).map { it.toString() }
    }

    /** 이미지 디렉터리 안에서 복사하고, 원본에서 가져온 확장자를 돌려준다. */
    suspend fun copyImageFile(sourceFileNameWithExt: String, targetFileName: String): Result<String> = io {
        val source = imageDir() / sourceFileNameWithExt
        if (!fileSystem.exists(source)) error("원본 이미지 파일을 찾을 수 없습니다.")

        val ext = source.name.substringAfterLast('.', "")
        if (ext.isBlank()) error("원본 이미지 확장자를 알 수 없습니다.")

        fileSystem.copy(source, imageDir() / "$targetFileName.$ext")
        ext
    }

    /**
     * 이미 우리 규격으로 인코딩된 그림을 그대로 쓴다.
     *
     * 다시 디코드하지 않으므로 압축 저장의 다운샘플에 걸려 크기가 절반으로 줄지 않는다 —
     * 편집 캔버스는 상한인 2048px 로 저장될 수 있어야 한다.
     */
    suspend fun saveEncodedImage(imageData: ByteArray, fileName: String, ext: String): Result<Unit> = io {
        fileSystem.write(imageDir() / "$fileName.$ext") { write(imageData) }
    }

    suspend fun saveLyrics(text: String, fileName: String, synced: Boolean): Result<String> = io {
        val ext = if (synced) LyricsFile.SYNCED_EXT else LyricsFile.PLAIN_EXT
        fileSystem.write(lyricDir() / "$fileName.$ext") { writeUtf8(text) }
        ext
    }

    suspend fun fetchLyrics(fileNameWithExt: String): Result<String> = io {
        val file = lyricDir() / fileNameWithExt
        if (!fileSystem.exists(file)) error("가사 파일을 찾을 수 없습니다.")
        fileSystem.read(file) { readUtf8() }
    }

    suspend fun getFileSizeBytes(fileFullPath: String): Result<Long> = io {
        val metadata = fileSystem.metadataOrNull(fileFullPath.toPath()) ?: error("파일을 찾을 수 없습니다.")
        metadata.size ?: error("파일 용량을 읽을 수 없습니다.")
    }

    suspend fun getImageFileInfo(fileFullPath: String): Result<ImageFileInfo> = io {
        fileSystem.read(fileFullPath.toPath()) { ImageHeaderReader.read(this) } ?: error("그림 형식을 알 수 없습니다.")
    }

    suspend fun deleteFileAtFullPath(fileFullPath: String): Result<Unit> = io {
        fileSystem.delete(fileFullPath.toPath(), mustExist = false)
    }

    suspend fun listAudioAndImageFileFullPaths(): Result<List<String>> = io {
        filesIn(audioDir()).map { it.toString() } + filesIn(imageDir()).map { it.toString() }
    }

    suspend fun appendAppLog(date: String, line: String): Result<Unit> = io {
        fileSystem.appendingSink(logDir() / "$date.$LOG_EXT").buffer().use { it.writeUtf8("$line\n") }
        logFilesNewestFirst().drop(MAX_LOG_FILE_COUNT).forEach { fileSystem.delete(it, mustExist = false) }
    }

    suspend fun fetchAppLogDateList(): Result<List<String>> = io {
        logFilesNewestFirst().map { it.name.removeSuffix(".$LOG_EXT") }
    }

    suspend fun fetchAppLogLineList(date: String): Result<List<String>> = io {
        val file = logDir() / "$date.$LOG_EXT"
        if (!fileSystem.exists(file)) return@io emptyList()
        fileSystem.read(file) { readUtf8() }.lines().filter { it.isNotEmpty() }.asReversed()
    }

    suspend fun fetchAppLogFileFullPaths(): Result<List<String>> = io {
        logFilesNewestFirst().map { it.toString() }
    }

    private fun logFilesNewestFirst(): List<Path> =
        filesIn(logDir()).filter { it.name.endsWith(".$LOG_EXT") }.sortedByDescending { it.name }

    private fun filesIn(dir: Path): List<Path> =
        fileSystem.list(dir).filter { fileSystem.metadataOrNull(it)?.isRegularFile == true }

    private fun Path.ensured(): Path = also { fileSystem.createDirectories(it) }

    private suspend fun <T> io(block: () -> T): Result<T> = suspendRunCatching { withContext(Dispatchers.IO) { block() } }

    companion object {
        const val LOG_EXT = "log"
    }
}
