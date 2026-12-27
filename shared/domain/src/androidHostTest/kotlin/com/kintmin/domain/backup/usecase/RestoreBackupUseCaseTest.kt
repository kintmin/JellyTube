package com.kintmin.domain.backup.usecase

import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationThumbnailEdit
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assume.assumeTrue
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.audio_media.model.DownloadedAudioFile
import com.kintmin.domain.audio_media.model.MediaDownloadException
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.model.BackupStatus
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.device_transfer.model.MigrationApplyResult
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationDeviceAudioMatch
import com.kintmin.domain.device_transfer.model.MigrationDownloadSettings
import com.kintmin.domain.device_transfer.model.MigrationEditProject
import com.kintmin.domain.device_transfer.model.MigrationEndpoint
import com.kintmin.domain.device_transfer.model.MigrationFailure
import com.kintmin.domain.device_transfer.model.MigrationFailureReason
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileEntry
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationPlan
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationRef
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationStagingArea
import com.kintmin.domain.device_transfer.model.MigrationStep
import com.kintmin.domain.device_transfer.model.MigrationSummary
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.device_transfer.model.MigrationTrackAddition
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.log.AppLog
import com.kintmin.log.HIDDEN_TEXT
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RestoreBackupUseCaseTest {

    private val playlistRepository = mockk<PlaylistRepository> {
        coEvery { ensureSystemPlaylists() } returns Result.success(Unit)
    }
    private val audioTrackRepository = mockk<AudioTrackRepository> {
        coEvery { updateShouldInsertAtTopOnDownload(any()) } returns Result.success(Unit)
        coEvery { updatePlaylistIdOnDownload(any()) } returns Result.success(Unit)
    }
    private val audioMediaRepository = mockk<AudioMediaRepository> {
        coEvery { downloadAudioFile(any()) } answers {
            val id = firstArg<String>().substringAfterLast('/')
            Result.success(DownloadedAudioFile("uuid-$id.m4a", "/audio/uuid-$id.m4a", 200))
        }
        coEvery { saveThumbnail(any(), any()) } answers { Result.success("${secondArg<String>()}.webp") }
        coEvery { deleteFileAtFullPath(any()) } returns Result.success(Unit)
    }
    private val appLog = mockk<AppLog>(relaxed = true)
    private val backupRepository = mockk<BackupRepository> {
        every { getStatusFlow() } returns flowOf(BackupStatus(null, null, null, null))
        coEvery { adoptInstallId(any()) } returns Result.success(Unit)
    }
    private val targetSystem = listOf(
        MigrationPlaylist(1, "전체", "", null, 0, PlaylistType.TOTAL, 0),
        MigrationPlaylist(2, "미분류", "", null, 0, PlaylistType.UNCATEGORIZED, 0),
        MigrationPlaylist(3, "즐겨찾기", "", null, 0, PlaylistType.FAVORITE, 0),
    )
    private val emptyTarget = MigrationSnapshot(emptyList(), targetSystem, emptyList(), emptyList(), emptyList())

    private fun audio(
        id: Int,
        source: String,
        audioFile: String,
        image: String? = null,
        lyric: String? = null,
        edited: String? = null,
    ) = MigrationAudioMedia(
        id = id, source = source, name = "곡$id", artist = "", description = "", rawAudioDurationSeconds = 1,
        audioFile = MigrationAudioFile.App(audioFile), imageFileName = image, lyricFileName = lyric, tjKaraokeNumber = null,
        editedAudioFileName = edited, editedAudioDurationSeconds = edited?.let { 1 }, createdTimeMillis = id.toLong(),
    )

    private fun backup(
        audios: List<MigrationAudioMedia>,
        playlists: List<MigrationPlaylist> = emptyList(),
        tracks: List<MigrationTrack> = emptyList(),
        steps: List<MigrationStep> = emptyList(),
        lyrics: Map<String, String> = emptyMap(),
        installId: String? = null,
        editProjects: List<MigrationEditProject> = emptyList(),
    ) = BackupContent(MigrationSnapshot(audios, playlists, tracks, editProjects, steps), null, lyrics, 0, installId)

    private class FakeRepository(
        private val target: MigrationSnapshot,
        private val alreadyStaged: Set<MigrationFile> = emptySet(),
        private val failApply: Boolean = false,
        /** 반영이 커밋된 직후, 돌아오기 전에 부른다. */
        private val afterApplyCommitted: () -> Unit = {},
        /** 이 기기에서 찾을 수 있는 기기 파일. */
        private val deviceFiles: Map<MigrationAudioFile.Device, MigrationDeviceAudioMatch> = emptyMap(),
    ) : DataMigrationRepository {
        val calls = mutableListOf<String>()
        val staged = mutableSetOf<MigrationFile>()
        val stagedTexts = mutableMapOf<String, String>()
        var appliedPlan: MigrationPlan? = null

        override suspend fun exportData(scope: MigrationScope) = error("복원에서 부르지 않는다")
        override suspend fun resolveFilePath(file: MigrationFile) = Result.success("/${file.kind}/${file.name}")
        override suspend fun fetchSnapshot() = Result.success(target)
        override fun isPlayableAudioFile(fileName: String) = error("복원에서 부르지 않는다")
        override suspend fun pair(endpoint: MigrationEndpoint, code: String) = error("복원에서 부르지 않는다")
        override suspend fun fetchRemoteExport(endpoint: MigrationEndpoint, token: String) = error("복원에서 부르지 않는다")
        override suspend fun stageFile(
            area: MigrationStagingArea,
            endpoint: MigrationEndpoint,
            token: String,
            entry: MigrationFileEntry,
            onReceived: (Long) -> Unit,
        ) = error("복원에서 부르지 않는다")

        override suspend fun stageLocalFile(area: MigrationStagingArea, fileFullPath: String, file: MigrationFile): Result<Unit> {
            check(area == MigrationStagingArea.RESTORE)
            staged += file
            return Result.success(Unit)
        }

        override suspend fun matchDeviceAudio(area: MigrationStagingArea, deviceAudio: MigrationAudioFile.Device): Result<MigrationDeviceAudioMatch?> {
            check(area == MigrationStagingArea.RESTORE)
            val match = deviceFiles[deviceAudio]
            match?.imageFileName?.let { staged += MigrationFile(MigrationFileKind.IMAGE, it) }
            return Result.success(match)
        }

        override suspend fun stageText(area: MigrationStagingArea, file: MigrationFile, text: String): Result<Unit> {
            check(area == MigrationStagingArea.RESTORE)
            staged += file
            stagedTexts[file.name] = text
            return Result.success(Unit)
        }

        override suspend fun computeDeviceAudioSha256(uri: String): Result<String> =
            deviceFiles.keys.firstOrNull { it.uri == uri }?.let { Result.success(it.sha256) } ?: Result.failure(Exception("없음"))

        override suspend fun fetchStagedFiles(area: MigrationStagingArea) =
            Result.success(alreadyStaged + staged).also { check(area == MigrationStagingArea.RESTORE) }

        override suspend fun applyPlan(area: MigrationStagingArea, plan: MigrationPlan): Result<MigrationApplyResult> {
            check(area == MigrationStagingArea.RESTORE)
            calls += "apply"
            if (failApply) return Result.failure(IllegalStateException("디스크 가득"))
            appliedPlan = plan
            afterApplyCommitted()
            return Result.success(MigrationApplyResult(plan.newPlaylists.associate { it.id to it.id + 1000 }))
        }

        override suspend fun clearStaging(area: MigrationStagingArea): Result<Unit> {
            check(area == MigrationStagingArea.RESTORE)
            calls += "clear"
            return Result.success(Unit)
        }

        override suspend fun clearStaleStaging(area: MigrationStagingArea, idleSinceMillis: Long) = error("복원에서 부르지 않는다")

        override suspend fun notifyFinished(endpoint: MigrationEndpoint, token: String, summary: MigrationSummary) =
            error("복원에서 부르지 않는다")

        override suspend fun notifyDeclined(endpoint: MigrationEndpoint, token: String) =
            error("복원에서 부르지 않는다")
    }

    private fun useCase(repository: DataMigrationRepository) =
        RestoreBackupUseCase(repository, playlistRepository, audioTrackRepository, audioMediaRepository, backupRepository, appLog)

    @Test
    fun `아직 백업한 적 없는 설치는 되돌린 백업의 설치 값을 이어받는다`() = runTest {
        useCase(FakeRepository(emptyTarget))(backup(audios = emptyList(), installId = "이전-설치")) {}

        coVerify { backupRepository.adoptInstallId("이전-설치") }
    }

    @Test
    fun `이미 백업하던 설치는 자기 계보를 지킨다`() = runTest {
        every { backupRepository.getStatusFlow() } returns flowOf(BackupStatus(null, 1_000, null, null))

        useCase(FakeRepository(emptyTarget))(backup(audios = emptyList(), installId = "이전-설치")) {}

        coVerify(exactly = 0) { backupRepository.adoptInstallId(any()) }
    }

    @Test
    fun `설치 값이 없는 옛 백업은 이을 것이 없다`() = runTest {
        useCase(FakeRepository(emptyTarget))(backup(audios = emptyList())) {}

        coVerify(exactly = 0) { backupRepository.adoptInstallId(any()) }
    }

    @Test
    fun `설치 값을 적지 못해도 이미 반영된 복원을 중단으로 되돌리지 않는다`() = runTest {
        every { backupRepository.getStatusFlow() } returns flow { throw IllegalStateException("설정을 읽지 못함") }

        val result = useCase(FakeRepository(emptyTarget))(backup(audios = emptyList(), installId = "이전-설치")) {}

        assertTrue(result.isSuccess)
    }

    @Test
    fun `비밀모드 없이 복원해도 비밀 곡의 이름과 주소는 로그에서 가리고 나머지는 남긴다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        coEvery { audioMediaRepository.downloadAudioFile(any()) } returns Result.failure(Exception("boom"))

        useCase(FakeRepository(emptyTarget))(
            backup(
                audios = listOf(audio(201, "https://youtu.be/s", "s.webm"), audio(202, "https://youtu.be/p", "p.webm")),
                playlists = listOf(MigrationPlaylist(60, "비밀", "", null, 0, PlaylistType.SECRET, 0)),
                tracks = listOf(MigrationTrack(60, 201, 0)),
            ),
        ) {}

        verify {
            appLog.sendErrorLog(match { HIDDEN_TEXT in it.message })
            appLog.sendErrorLog(match { "곡202" in it.message && "https://youtu.be/p" in it.message })
        }
        verify(inverse = true) {
            appLog.sendErrorLog(match { "곡201" in it.message || "youtu.be/s" in it.message })
        }
    }

    @Test
    fun `유튜브 곡은 다시 받아 백업의 이름으로 쌓고 한 번에 반영한다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        val repository = FakeRepository(emptyTarget)

        val summary = useCase(repository)(
            backup(
                audios = listOf(audio(101, "https://youtu.be/a", "aaa.webm", image = "img1.jpg", lyric = "l1.lrc")),
                lyrics = mapOf("l1.lrc" to "[00:01.00]가사"),
            ),
            {},
        ).getOrThrow()

        val restored = repository.appliedPlan!!.newAudioMedias.single()
        assertEquals(MigrationAudioFile.App("aaa.m4a"), restored.audioFile)
        assertEquals("img1.webp", restored.imageFileName)
        assertEquals("l1.lrc", restored.lyricFileName)
        assertEquals(200L, restored.rawAudioDurationSeconds)
        assertEquals(
            setOf(
                MigrationFile(MigrationFileKind.AUDIO, "aaa.m4a"),
                MigrationFile(MigrationFileKind.IMAGE, "img1.webp"),
                MigrationFile(MigrationFileKind.LYRIC, "l1.lrc"),
            ),
            repository.staged,
        )
        assertEquals(repository.staged, repository.appliedPlan!!.requiredFiles)
        assertEquals("[00:01.00]가사", repository.stagedTexts["l1.lrc"])
        assertEquals(MigrationSummary(1, 0, 1, emptyList()), summary)
    }

    @Test
    fun `원본이 유튜브가 아닌 곡은 받지 않고 복원 불가로 남긴다`() = runTest {
        val repository = FakeRepository(emptyTarget)

        val summary = useCase(repository)(backup(listOf(audio(101, "content://media/1", "a.m4a"))), {}).getOrThrow()

        assertEquals(listOf(MigrationFailure("곡101", MigrationFailureReason.NOT_RESTORABLE)), summary.failures)
        assertTrue(repository.appliedPlan!!.newAudioMedias.isEmpty())
        coVerify(exactly = 0) { audioMediaRepository.downloadAudioFile(any()) }
    }

    @Test
    fun `기기에 같은 파일이 있으면 받지 않고 그 파일을 가리키는 곡으로 들인다`() = runTest {
        val deviceAudio = MigrationAudioFile.Device("content://media/external/audio/media/1", "abc")
        val repository = FakeRepository(emptyTarget, deviceFiles = mapOf(deviceAudio to MigrationDeviceAudioMatch("art.jpg")))

        val summary = useCase(repository)(
            backup(
                audios = listOf(audio(101, "fileShare://sha256/abc", "device.abc.Y29udGVudA", image = "gone.jpg", lyric = "l1.lrc").copy(audioFile = deviceAudio)),
                lyrics = mapOf("l1.lrc" to "[00:01.00]가사"),
            ),
            {},
        ).getOrThrow()

        val plan = repository.appliedPlan!!
        val restored = plan.newAudioMedias.single()
        assertEquals(deviceAudio, restored.audioFile)
        assertEquals("art.jpg", restored.imageFileName)
        assertEquals("l1.lrc", restored.lyricFileName)
        assertTrue(summary.failures.isEmpty())
        coVerify(exactly = 0) { audioMediaRepository.downloadAudioFile(any()) }
    }

    @Test
    fun `기기로 옮긴 유튜브 곡은 같은 파일이 없으면 다시 받아 앱 파일로 들인다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        val repository = FakeRepository(emptyTarget)
        val deviceAudio = MigrationAudioFile.Device("content://media/external/audio/media/1", "abc")

        useCase(repository)(backup(listOf(audio(101, "https://youtu.be/a", "device.abc.Y29udGVudA").copy(audioFile = deviceAudio))), {})
            .getOrThrow()

        val restored = repository.appliedPlan!!.newAudioMedias.single()
        assertTrue(restored.appAudioFile in repository.appliedPlan!!.requiredFiles)
    }

    @Test
    fun `기기 파일을 찾지 못한 곡은 유튜브 곡이 아니면 들이지 않고 그 사유를 남긴다`() = runTest {
        val repository = FakeRepository(emptyTarget)
        val deviceAudio = MigrationAudioFile.Device("content://media/external/audio/media/1", "abc")

        val summary = useCase(repository)(
            backup(listOf(audio(101, "fileShare://sha256/abc", "device.abc.Y29udGVudA").copy(audioFile = deviceAudio))),
            {},
        ).getOrThrow()

        assertEquals(listOf(MigrationFailure("곡101", MigrationFailureReason.DEVICE_AUDIO_NOT_FOUND)), summary.failures)
        assertTrue(repository.appliedPlan!!.newAudioMedias.isEmpty())
    }

    @Test
    fun `이미 있는 곡은 받지 않고 기존 곡을 재생목록에 넣는다`() = runTest {
        val target = emptyTarget.copy(audioMedias = listOf(audio(7, "https://www.youtube.com/watch?v=a", "mine.m4a")))
        val repository = FakeRepository(target)

        useCase(repository)(
            backup(
                audios = listOf(audio(101, "https://youtu.be/a", "aaa.m4a")),
                playlists = listOf(MigrationPlaylist(50, "드라이브", "", null, 0, PlaylistType.USER, 0)),
                tracks = listOf(MigrationTrack(50, 101, 0)),
            ),
            {},
        ).getOrThrow()

        val plan = repository.appliedPlan!!
        // 내 백업을 되돌리는 것이라 만든 시각을 그대로 둔다.
        assertTrue(plan.keepsOriginalTime)
        assertTrue(plan.newAudioMedias.isEmpty())
        assertTrue(MigrationTrackAddition(MigrationRef.Incoming(50), listOf(MigrationRef.Existing(7))) in plan.trackAdditions)
        coVerify(exactly = 0) { audioMediaRepository.downloadAudioFile(any()) }
    }

    @Test
    fun `내용이 같은 기기 곡이 이미 있으면 받지 않고 그 곡을 재생목록에 넣는다`() = runTest {
        val existing = audio(7, "fileShare://sha256/abc", "unused")
            .copy(audioFile = MigrationAudioFile.Device("content://media/external/audio/media/9", "abc"))
        val repository = FakeRepository(emptyTarget.copy(audioMedias = listOf(existing)))

        useCase(repository)(
            backup(
                audios = listOf(
                    audio(101, "https://youtu.be/a", "unused")
                        .copy(audioFile = MigrationAudioFile.Device("content://media/external/audio/media/1", "abc")),
                ),
                playlists = listOf(MigrationPlaylist(50, "드라이브", "", null, 0, PlaylistType.USER, 0)),
                tracks = listOf(MigrationTrack(50, 101, 0)),
            ),
            {},
        ).getOrThrow()

        val plan = repository.appliedPlan!!
        assertTrue(plan.newAudioMedias.isEmpty())
        assertTrue(MigrationTrackAddition(MigrationRef.Incoming(50), listOf(MigrationRef.Existing(7))) in plan.trackAdditions)
        coVerify(exactly = 0) { audioMediaRepository.downloadAudioFile(any()) }
    }

    @Test
    fun `임시 공간에 쌓여 있는 곡은 다시 받지 않는다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        val repository = FakeRepository(emptyTarget, alreadyStaged = setOf(MigrationFile(MigrationFileKind.AUDIO, "aaa.m4a")))

        useCase(repository)(backup(listOf(audio(101, "https://youtu.be/a", "aaa.webm"))), {}).getOrThrow()

        assertEquals(MigrationAudioFile.App("aaa.m4a"), repository.appliedPlan!!.newAudioMedias.single().audioFile)
        coVerify(exactly = 0) { audioMediaRepository.downloadAudioFile(any()) }
    }

    @Test
    fun `다시 받지 못한 곡만 빼고 나머지는 반영한다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        coEvery { audioMediaRepository.downloadAudioFile("https://youtu.be/b") } returns Result.failure(IllegalStateException("429"))
        val repository = FakeRepository(emptyTarget)

        val summary = useCase(repository)(
            backup(listOf(audio(101, "https://youtu.be/a", "a.m4a"), audio(102, "https://youtu.be/b", "b.m4a"))),
            {},
        ).getOrThrow()

        assertEquals(listOf(101), repository.appliedPlan!!.newAudioMedias.map { it.id })
        assertEquals(
            listOf(MigrationFailure("곡102", MigrationFailureReason.REDOWNLOAD_FAILED, DownloadFailureCause.UNKNOWN)),
            summary.failures,
        )
    }

    @Test
    fun `다시 해도 받을 수 없는 곡은 다시 시도하지 않고 원인을 남긴다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        coEvery { audioMediaRepository.downloadAudioFile("https://youtu.be/b") } returns
            Result.failure(MediaDownloadException(DownloadFailureCause.PRIVATE))
        val repository = FakeRepository(emptyTarget)

        val summary = useCase(repository)(backup(listOf(audio(102, "https://youtu.be/b", "b.m4a"))), {}).getOrThrow()

        assertEquals(
            listOf(MigrationFailure("곡102", MigrationFailureReason.REDOWNLOAD_FAILED, DownloadFailureCause.PRIVATE)),
            summary.failures,
        )
        coVerify(exactly = 1) { audioMediaRepository.downloadAudioFile("https://youtu.be/b") }
    }

    @Test
    fun `썸네일을 받지 못해도 곡은 들이고 이미지만 비운다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        coEvery { audioMediaRepository.saveThumbnail(any(), any()) } returns Result.failure(IllegalStateException("404"))
        val repository = FakeRepository(emptyTarget)

        useCase(repository)(backup(listOf(audio(101, "https://youtu.be/a", "a.m4a", image = "i.jpg"))), {}).getOrThrow()

        assertNull(repository.appliedPlan!!.newAudioMedias.single().imageFileName)
    }

    @Test
    fun `편집본은 복원하지 않아도 편집 배치는 돌아온다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        val repository = FakeRepository(emptyTarget)

        useCase(repository)(
            backup(
                audios = listOf(audio(101, "https://youtu.be/a", "a.m4a", edited = "a-edit.m4a")),
                editProjects = listOf(MigrationEditProject(101, "{\"parts\":[]}")),
            ),
            {},
        ).getOrThrow()

        assertEquals(listOf(MigrationEditProject(101, "{\"parts\":[]}")), repository.appliedPlan!!.editProjects)
    }

    @Test
    fun `편집본과 커스텀 플레이리스트 이미지는 복원하지 않는다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        val repository = FakeRepository(emptyTarget)

        useCase(repository)(
            backup(
                audios = listOf(audio(101, "https://youtu.be/a", "a.m4a", edited = "a-edit.m4a")),
                playlists = listOf(MigrationPlaylist(50, "드라이브", "", "cover.webp", 0, PlaylistType.USER, 0)),
            ),
            {},
        ).getOrThrow()

        val plan = repository.appliedPlan!!
        assertNull(plan.newAudioMedias.single().editedAudioFileName)
        assertNull(plan.newPlaylists.single().customImageFileName)
        assertEquals(setOf(MigrationFile(MigrationFileKind.AUDIO, "a.m4a")), plan.requiredFiles)
    }

    @Test
    fun `걸음수는 그대로 넘긴다`() = runTest {
        val repository = FakeRepository(emptyTarget)
        val steps = listOf(MigrationStep(1_000, 42))

        useCase(repository)(backup(audios = emptyList(), steps = steps), {}).getOrThrow()

        assertEquals(steps, repository.appliedPlan!!.steps)
    }

    @Test
    fun `반영이 커밋된 직후 멈춰도 임시 공간 정리와 다운로드 설정 반영까지 마친다`() = runTest {
        lateinit var job: Job
        val repository = FakeRepository(emptyTarget, afterApplyCommitted = { job.cancel() })
        val withSettings = backup(listOf(audio(101, "https://youtu.be/a", "a.m4a")))
            .copy(downloadSettings = MigrationDownloadSettings(shouldInsertAtTop = true, playlistId = null))

        job = launch { useCase(repository)(withSettings) {} }
        job.join()

        assertTrue(job.isCancelled)
        assertEquals(listOf("apply", "clear"), repository.calls)
        coVerify { audioTrackRepository.updateShouldInsertAtTopOnDownload(true) }
    }

    @Test
    fun `반영이 실패하면 쌓아 둔 파일을 비우지 않아 다시 부르면 이어 받는다`() = runTest {
        val repository = FakeRepository(emptyTarget, failApply = true)

        val result = useCase(repository)(backup(listOf(audio(101, "https://youtu.be/a", "a.m4a"))), {})

        assertTrue(result.isFailure)
        assertEquals(listOf("apply"), repository.calls)
    }

    @Test
    fun `프로젝트에 얹은 기기 음원은 내용이 같은 파일에만 다시 잇는다`() = runTest {
        val uris = listOf("content://same", "content://other", "content://gone", "content://unknown")
        val project = melodyProject(uris.map { MelodyMaterial.DeviceAudio(it, title = it) })
        val repository = FakeRepository(
            emptyTarget,
            deviceFiles = mapOf(
                MigrationAudioFile.Device("content://same", "a") to MigrationDeviceAudioMatch(null),
                MigrationAudioFile.Device("content://other", "바뀐 내용") to MigrationDeviceAudioMatch(null),
                MigrationAudioFile.Device("content://unknown", "d") to MigrationDeviceAudioMatch(null),
            ),
        )
        val backup = backup(audios = emptyList()).let { it.copy(snapshot = it.snapshot.copy(melodyProjects = listOf(project))) }
            .copy(melodyDeviceAudioSha256 = mapOf("content://same" to "a", "content://other" to "b", "content://gone" to "c"))

        useCase(repository)(backup) {}.getOrThrow()

        val materials = repository.appliedPlan!!.melodyProjects.single().project.score.materials.map { it as MelodyMaterial.DeviceAudio }
        assertEquals(listOf("content://same"), materials.map { it.uri }.filter { it.isNotEmpty() })
        // 끊긴 것도 무엇을 다시 고를지 알 수 있어야 한다.
        assertEquals(uris, materials.map { it.title })
    }

    @Test
    fun `백업에 없는 그림과 음원을 쓰는 문서와 프로젝트가 있어도 복원이 실패하지 않게 옮길 파일에서 뺀다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        val repository = FakeRepository(emptyTarget)
        val base = backup(audios = listOf(audio(201, "https://youtu.be/a", "a.webm")))
        val backup = base.copy(
            snapshot = base.snapshot.copy(
                audioMediaThumbnailEdits = listOf(MigrationThumbnailEdit(201, "{}", listOf("sticker.webp"))),
                melodyProjects = listOf(melodyProject(listOf(MelodyMaterial.CopiedAudio("a.mp3", "녹음")))),
            ),
        )

        useCase(repository)(backup) {}.getOrThrow()

        val plan = repository.appliedPlan!!
        assertEquals(repository.staged, plan.requiredFiles)
        assertEquals(1, plan.audioMediaThumbnailEdits.size)
        assertEquals(1, plan.melodyProjects.size)
    }

    private fun melodyProject(materials: List<MelodyMaterial>) = MigrationMelodyProject(
        name = "새 멜로디",
        score = MelodyScore(layers = materials.map { MelodyAudioLayer.initial(it, 1_000) }),
        createdTimeMillis = 1, changedTimeMillis = 1, savedTimeMillis = null, audioMediaId = null,
    )
}
