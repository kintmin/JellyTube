package com.kintmin.data.local_file

import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.Path
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileManagerCoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val root: Path by lazy { tempFolder.root.toOkioPath() }
    private val directories: AppDirectories by lazy {
        object : AppDirectories {
            override fun audio() = root / "audio"
            override fun image() = root / "image"
            override fun lyric() = root / AppDirectories.LYRIC_DIR_NAME
            override fun log() = root / AppDirectories.LOG_DIR_NAME
            override fun migrationStaging() = root / AppDirectories.MIGRATION_STAGING_DIR_NAME
            override fun installId() = root / "install_id"
        }
    }
    private val core by lazy { FileManagerCore(directories) }

    @Test
    fun `용량은 바이트로 읽고 없는 파일은 실패한다`() = runTest {
        val file = tempFolder.newFile("audio.mp3").apply { writeText("12345") }

        assertEquals(5L, core.getFileSizeBytes(file.path).getOrThrow())
        assertTrue(core.getFileSizeBytes((root / "없는-파일.mp3").toString()).isFailure)
    }

    @Test
    fun `로그는 최신 줄이 위로 오고 날짜는 최신순이다`() = runTest {
        core.appendAppLog("2026-01-01", "첫 줄")
        core.appendAppLog("2026-01-01", "둘째 줄")
        core.appendAppLog("2026-01-02", "다음 날")

        assertEquals(listOf("둘째 줄", "첫 줄"), core.fetchAppLogLineList("2026-01-01").getOrThrow())
        assertEquals(listOf("2026-01-02", "2026-01-01"), core.fetchAppLogDateList().getOrThrow())
        assertEquals(emptyList<String>(), core.fetchAppLogLineList("2025-12-31").getOrThrow())
    }

    @Test
    fun `로그 파일은 보관 개수를 넘으면 오래된 것부터 지운다`() = runTest {
        val days = (1..MAX_LOG_FILE_COUNT + 2).map { day -> "2026-01-${day.toString().padStart(2, '0')}" }
        days.forEach { day -> core.appendAppLog(day, "줄") }

        val dates = core.fetchAppLogDateList().getOrThrow()
        assertEquals(days.takeLast(MAX_LOG_FILE_COUNT).reversed(), dates)
        assertEquals(dates.size, core.fetchAppLogFileFullPaths().getOrThrow().size)
    }

    @Test
    fun `가사는 싱크 여부로 확장자를 정하고 다시 읽는다`() = runTest {
        assertEquals("lrc", core.saveLyrics("[00:01.00]가사", "a", synced = true).getOrThrow())
        assertEquals("txt", core.saveLyrics("가사", "b", synced = false).getOrThrow())

        assertEquals("[00:01.00]가사", core.fetchLyrics("a.lrc").getOrThrow())
        assertTrue(core.fetchLyrics("없음.lrc").isFailure)
    }

    @Test
    fun `음원과 이미지 디렉터리의 파일만 모으고 지운다`() = runTest {
        val audio = core.getAudioFileFullPath("a.m4a").getOrThrow()
        val image = core.getImageFileFullPath("a.webp").getOrThrow()
        java.io.File(audio).writeText("a")
        java.io.File(image).writeText("i")
        java.io.File(core.audioDir().toString(), "sub").mkdirs()

        assertEquals(setOf(audio, image), core.listAudioAndImageFileFullPaths().getOrThrow().toSet())

        core.deleteFileAtFullPath(audio).getOrThrow()
        core.deleteFileAtFullPath(audio).getOrThrow()
        assertEquals(listOf(image), core.listAudioAndImageFileFullPaths().getOrThrow())
    }

    @Test
    fun `이미지는 원본을 남기고 확장자를 유지해 복사한다`() = runTest {
        val source = core.getImageFileFullPath("원본.webp").getOrThrow()
        java.io.File(source).writeText("그림")

        assertEquals("webp", core.copyImageFile("원본.webp", "사본").getOrThrow())

        assertEquals("그림", java.io.File(core.getImageFileFullPath("사본.webp").getOrThrow()).readText())
        assertTrue(java.io.File(source).exists())
    }

    @Test
    fun `복사할 원본이 없으면 실패한다`() = runTest {
        assertTrue(core.copyImageFile("없음.webp", "사본").isFailure)
    }

    // 음원·이미지 자리는 외부 저장소라 앱이 사는 동안에도 사라질 수 있다.
    @Test
    fun `디렉터리가 사라져도 훑기는 스스로 되살린다`() = runTest {
        core.getAudioFileFullPath("a.m4a").getOrThrow()
        java.io.File(core.audioDir().toString()).deleteRecursively()
        java.io.File(core.imageDir().toString()).deleteRecursively()

        assertEquals(emptyList<String>(), core.listAudioAndImageFileFullPaths().getOrThrow())
    }

    // 경로 조회는 곡 수만큼 도므로, 한 번이라도 파일시스템을 건드리면 그 수만큼 곱해진다.
    @Test
    fun `경로를 되물어도 파일시스템을 다시 건드리지 않는다`() {
        val countingFileSystem = CountingFileSystem(FileSystem.SYSTEM)
        val core = FileManagerCore(directories, countingFileSystem)

        core.getAudioFileFullPath("a.m4a").getOrThrow()
        core.getImageFileFullPath("a.webp").getOrThrow()
        core.getLyricFileFullPath("a.lrc").getOrThrow()
        val afterFirstTouch = countingFileSystem.callCount

        repeat(500) {
            core.getAudioFileFullPath("$it.m4a").getOrThrow()
            core.getImageFileFullPath("$it.webp").getOrThrow()
            core.getLyricFileFullPath("$it.lrc").getOrThrow()
        }

        assertEquals(afterFirstTouch, countingFileSystem.callCount)
    }

    private class CountingFileSystem(delegate: FileSystem) : ForwardingFileSystem(delegate) {
        var callCount = 0
            private set

        override fun onPathParameter(path: Path, functionName: String, parameterName: String): Path {
            callCount++
            return path
        }
    }
}
