package com.kintmin.data.local_file

import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.lyrics.LyricsFile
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

    companion object {
        const val LYRIC_DIR_NAME = "lyrics"
        const val LOG_DIR_NAME = "app_logs"
        const val MIGRATION_STAGING_DIR_NAME = "migration_staging"
    }
}

internal class FileManagerCore(
    private val directories: AppDirectories,
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
) {
    // 경로를 묻는 길이 곡 수만큼 돌아, 디렉터리 확인을 매번 하면 그 수만큼 syscall 이 난다.
    // 앱이 사는 동안 지워질 수 없는 자리라 처음 쓸 때 한 번 만들고 들고 있는다.
    private val audio by lazy { directories.audio().ensured() }
    private val image by lazy { directories.image().ensured() }
    private val lyric by lazy { directories.lyric().ensured() }
    private val log by lazy { directories.log().ensured() }

    fun audioDir(): Path = audio

    fun imageDir(): Path = image

    private fun lyricDir(): Path = lyric

    private fun logDir(): Path = log

    fun getFileNameWithExt(fileFullPath: String): Result<String> = runCatching { fileFullPath.toPath().name }

    fun getAudioDownloadBasePath(fileName: String): Result<String> = runCatching { (audioDir() / fileName).toString() }

    fun getAudioFileFullPath(fileNameWithExt: String): Result<String> = runCatching { (audioDir() / fileNameWithExt).toString() }

    fun getImageFileFullPath(fileNameWithExt: String): Result<String> = runCatching { (imageDir() / fileNameWithExt).toString() }

    fun getLyricFileFullPath(fileNameWithExt: String): Result<String> = runCatching { (lyricDir() / fileNameWithExt).toString() }

    fun getMigrationStagingDirPath(): Result<String> = runCatching { directories.migrationStaging().ensured().toString() }

    fun getInstallIdDirPath(): Result<String> = runCatching { directories.installId().ensured().toString() }

    /** 이미지 디렉터리 안에서 복사하고, 원본에서 가져온 확장자를 돌려준다. */
    suspend fun copyImageFile(sourceFileNameWithExt: String, targetFileName: String): Result<String> = io {
        val source = imageDir() / sourceFileNameWithExt
        if (!fileSystem.exists(source)) error("원본 이미지 파일을 찾을 수 없습니다.")

        val ext = source.name.substringAfterLast('.', "")
        if (ext.isBlank()) error("원본 이미지 확장자를 알 수 없습니다.")

        fileSystem.copy(source, imageDir() / "$targetFileName.$ext")
        ext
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
