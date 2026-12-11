package com.kintmin.data.repository_impl

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_file.DirectoryFileManager
import com.kintmin.data.network.data_source.MigrationDataSource
import com.kintmin.domain.data_migration.MigrationPlanner
import com.kintmin.domain.data_migration.model.MigrationAudioMedia
import com.kintmin.domain.data_migration.model.MigrationEndpoint
import com.kintmin.domain.data_migration.model.MigrationFile
import com.kintmin.domain.data_migration.model.MigrationFileEntry
import com.kintmin.domain.data_migration.model.MigrationFileKind
import com.kintmin.domain.data_migration.model.MigrationFileUnavailableException
import com.kintmin.domain.data_migration.model.MigrationRef
import com.kintmin.domain.data_migration.model.MigrationSnapshot
import com.kintmin.domain.data_migration.model.MigrationStagingArea
import com.kintmin.domain.data_migration.model.MigrationTrackAddition
import com.kintmin.fileshare.MigrationManifestDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.Sink
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DataMigrationRepositoryImplTest {

    private val fileSystem = FileSystem.SYSTEM
    private val root: Path = (NSTemporaryDirectory() + NSUUID().UUIDString).toPath()
    private val endpoint = MigrationEndpoint("host", 1)
    private val area = MigrationStagingArea.TRANSFER
    private val remoteFiles = mutableMapOf("a.m4a" to byteArrayOf(1, 2, 3, 4))
    private var downloadCount = 0

    private lateinit var db: JellyTubeDatabase
    private lateinit var facade: AudioMediaFacade
    private lateinit var repository: DataMigrationRepositoryImpl

    @BeforeTest
    fun setup() {
        fileSystem.createDirectories(root)
        db = Room.inMemoryDatabaseBuilder<JellyTubeDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        facade = AudioMediaFacade(
            db = db,
            audioMediaDao = db.audioMediaDao(),
            playlistDao = db.playlistDao(),
            playlistTrackDao = db.playlistTrackDao(),
            audioEditProjectDao = db.audioEditProjectDao(),
            thumbnailEditProjectDao = db.thumbnailEditProjectDao(),
            stepDao = db.stepDao(),
            karaokePitchDao = db.karaokePitchDao(),
            listenEventDao = db.listenEventDao(),
        )
        repository = DataMigrationRepositoryImpl(facade, db.audioMediaDao(), DirectoryFileManager(root), FakeDataSource())
    }

    @AfterTest
    fun tearDown() {
        db.close()
        fileSystem.deleteRecursively(root)
    }

    private val audioEntry = MigrationFileEntry(MigrationFile(MigrationFileKind.AUDIO, "a.m4a"), size = 4)

    @Test
    fun `그 자리에서 읽는 곡은 보낼 때만 원본을 가리키고 받는 자리는 앱 음원 폴더다`() = runTest {
        val uri = "content://media/external/audio/media/7"
        db.audioMediaDao().insertAudioMedia(
            AudioMediaEntity(
                source = "quickShare://sha256/abc",
                name = "곡",
                artist = "",
                description = "",
                audioFileNameWithExt = null,
                externalAudioUri = uri,
                externalAudioFileName = "곡.flac",
            ),
        )
        val sent = facade.fetchMigrationSnapshot().audioMedias.single().audioFileName
        val file = MigrationFile(MigrationFileKind.AUDIO, sent)

        assertEquals("abc.flac", sent)
        assertEquals(uri, repository.resolveSendFilePath(file).getOrThrow())
        assertEquals((root / "audios" / "abc.flac").toString(), repository.resolveFilePath(file).getOrThrow())
    }

    @Test
    fun `받아 둔 파일은 다시 받지 않는다`() = runTest {
        repository.stageFile(area, endpoint, "t", audioEntry) {}.getOrThrow()
        repository.stageFile(area, endpoint, "t", audioEntry) {}.getOrThrow()

        assertEquals(1, downloadCount)
        assertTrue(fileSystem.exists(root / "staging" / area.name / "AUDIO" / "a.m4a"))
    }

    @Test
    fun `받은 크기가 다르면 실패하고 받아 둔 파일로 남지 않는다`() = runTest {
        val result = repository.stageFile(area, endpoint, "t", audioEntry.copy(size = 10)) {}

        // 그 파일 하나의 문제다. 이전 전체를 멈추지 않도록 따로 구분한다.
        assertTrue(result.exceptionOrNull() is MigrationFileUnavailableException)
        assertFalse(fileSystem.exists(root / "staging" / area.name / "AUDIO" / "a.m4a"))
    }

    @Test
    fun `반영하면 받아 둔 파일이 제자리로 가고 임시 공간을 비울 수 있다`() = runTest {
        facade.ensureSystemPlaylists()
        repository.stageFile(area, endpoint, "t", audioEntry) {}.getOrThrow()
        val plan = MigrationPlanner.plan(sourceWithOneAudio(), facade.fetchMigrationSnapshot())

        repository.applyPlan(area, plan).getOrThrow()
        repository.clearStaging(area).getOrThrow()

        assertTrue(byteArrayOf(1, 2, 3, 4).contentEquals(fileSystem.read(root / "audios" / "a.m4a") { readByteArray() }))
        assertFalse(fileSystem.exists(root / "staging" / area.name))
        assertEquals(1, db.audioMediaDao().getAll().size)
    }

    @Test
    fun `이 기기에서 만든 파일과 가사를 쌓아 두면 받아 둔 목록에 들고 반영할 수 있다`() = runTest {
        facade.ensureSystemPlaylists()
        val downloaded = root / "downloaded.m4a"
        fileSystem.write(downloaded) { write(byteArrayOf(1, 2, 3, 4)) }
        val lyric = MigrationFile(MigrationFileKind.LYRIC, "a.lrc")

        repository.stageLocalFile(area, downloaded.toString(), audioEntry.file).getOrThrow()
        repository.stageText(area, lyric, "[00:01.00]가사").getOrThrow()
        fileSystem.write(root / "staging" / area.name / "AUDIO" / "b.m4a.part") { write(byteArrayOf(9)) }

        assertFalse(fileSystem.exists(downloaded))
        assertEquals(setOf(audioEntry.file, lyric), repository.fetchStagedFiles(area).getOrThrow())
        val source = sourceWithOneAudio().let { s -> s.copy(audioMedias = s.audioMedias.map { it.copy(lyricFileName = "a.lrc") }) }
        repository.applyPlan(area, MigrationPlanner.plan(source, facade.fetchMigrationSnapshot())).getOrThrow()
        assertEquals("[00:01.00]가사", fileSystem.read(root / "lyrics" / "a.lrc") { readUtf8() })
    }

    @Test
    fun `DB 반영이 실패하면 옮긴 파일을 지우고 아무 행도 남기지 않는다`() = runTest {
        facade.ensureSystemPlaylists()
        repository.stageFile(area, endpoint, "t", audioEntry) {}.getOrThrow()
        val plan = MigrationPlanner.plan(sourceWithOneAudio(), facade.fetchMigrationSnapshot()).let {
            it.copy(trackAdditions = it.trackAdditions + MigrationTrackAddition(MigrationRef.Existing(9999), listOf(MigrationRef.Incoming(101))))
        }

        val result = repository.applyPlan(area, plan)

        assertTrue(result.isFailure)
        assertFalse(fileSystem.exists(root / "audios" / "a.m4a"))
        assertTrue(db.audioMediaDao().getAll().isEmpty())
    }

    @Test
    fun `옮기다 복사가 실패하면 반쯤 쓴 파일을 남기지 않는다`() {
        val source = root / "staged.m4a"
        val destination = root / "a.m4a"
        fileSystem.write(source) { write(byteArrayOf(1, 2, 3, 4)) }

        assertFails { FailingCopyFileSystem(fileSystem).moveFile(source, destination) }

        assertFalse(fileSystem.exists(destination))
        assertFalse(fileSystem.exists("$destination.part".toPath()))
        assertTrue(fileSystem.exists(source))
    }

    @Test
    fun `바로 옮길 수 없으면 임시 이름으로 복사한 뒤 바꿔 끼운다`() {
        val source = root / "staging" / "staged.m4a"
        val destination = root / "audios" / "a.m4a"
        fileSystem.createDirectories(source.parent!!)
        fileSystem.createDirectories(destination.parent!!)
        fileSystem.write(source) { write(byteArrayOf(1, 2, 3, 4)) }
        val recording = RecordingSinkFileSystem(fileSystem)

        recording.moveFile(source, destination)

        // 복사가 예외 없이 끊겨도 반쪽 파일이 목적지에 남지 않아야 한다 — 목적지에 직접 쓰지 않는다.
        assertEquals(listOf("$destination.part".toPath()), recording.openedSinks)
        assertTrue(byteArrayOf(1, 2, 3, 4).contentEquals(fileSystem.read(destination) { readByteArray() }))
        assertFalse(fileSystem.exists(source))
    }

    /** 다른 볼륨이라 바로 옮기지 못하고, 복사는 한 바이트 쓰고 실패한다. */
    private class FailingCopyFileSystem(delegate: FileSystem) : ForwardingFileSystem(delegate) {
        override fun atomicMove(source: Path, target: Path) = throw IOException("다른 볼륨")

        override fun sink(file: Path, mustCreate: Boolean): Sink {
            val delegate = super.sink(file, mustCreate)
            return object : Sink by delegate {
                override fun write(source: Buffer, byteCount: Long) {
                    delegate.write(source, 1)
                    throw IOException("저장 공간 부족")
                }
            }
        }
    }

    /** 볼륨이 다르면 바로 옮기지 못한다. 같은 폴더 안에서 이름을 바꿔 끼우는 것은 된다. */
    private class RecordingSinkFileSystem(delegate: FileSystem) : ForwardingFileSystem(delegate) {
        val openedSinks = mutableListOf<Path>()

        override fun atomicMove(source: Path, target: Path) {
            if (source.parent != target.parent) throw IOException("다른 볼륨")
            super.atomicMove(source, target)
        }

        override fun sink(file: Path, mustCreate: Boolean): Sink {
            openedSinks += file
            return super.sink(file, mustCreate)
        }
    }

    private fun sourceWithOneAudio() = MigrationSnapshot(
        audioMedias = listOf(
            MigrationAudioMedia(
                id = 101, source = "s", name = "곡", artist = "", description = "", rawAudioDurationSeconds = 1,
                audioFileName = "a.m4a", imageFileName = null, lyricFileName = null, tjKaraokeNumber = null,
                editedAudioFileName = null, editedAudioDurationSeconds = null, createdTimeMillis = 0,
            ),
        ),
        playlists = emptyList(), tracks = emptyList(), editProjects = emptyList(), steps = emptyList(),
    )

    private inner class FakeDataSource : MigrationDataSource {
        override suspend fun pair(host: String, port: Int, code: String) = Result.success("t")
        override suspend fun fetchManifest(host: String, port: Int, token: String) =
            Result.failure<MigrationManifestDto>(UnsupportedOperationException())

        override suspend fun finish(host: String, port: Int, token: String, newAudioMediaCount: Int, failedCount: Int) =
            Result.success(Unit)

        override suspend fun decline(host: String, port: Int, token: String) = Result.success(Unit)

        override suspend fun downloadFile(
            host: String,
            port: Int,
            token: String,
            kind: String,
            name: String,
            onChunk: (ByteArray, Int) -> Unit,
        ): Result<Unit> {
            downloadCount++
            val bytes = remoteFiles.getValue(name)
            onChunk(bytes, bytes.size)
            return Result.success(Unit)
        }
    }
}
