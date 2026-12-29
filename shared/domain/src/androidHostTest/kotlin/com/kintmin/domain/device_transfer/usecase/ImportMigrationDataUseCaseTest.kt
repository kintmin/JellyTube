package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationThumbnailEdit
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assume.assumeTrue
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.audio_media.model.DownloadedAudioFile
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.device_transfer.model.MigrationApplyResult
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationChoice
import com.kintmin.domain.device_transfer.model.MigrationDeclinedException
import com.kintmin.domain.device_transfer.model.MigrationDownloadSettings
import com.kintmin.domain.device_transfer.model.MigrationEditProject
import com.kintmin.domain.device_transfer.model.MigrationEndpoint
import com.kintmin.domain.device_transfer.model.MigrationExport
import com.kintmin.domain.device_transfer.model.MigrationFailure
import com.kintmin.domain.device_transfer.model.MigrationFailureReason
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileEntry
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationFileUnavailableException
import com.kintmin.domain.device_transfer.model.MigrationPlan
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationPreview
import com.kintmin.domain.device_transfer.model.MigrationProgress
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationStage
import com.kintmin.domain.device_transfer.model.MigrationStagingArea
import com.kintmin.domain.device_transfer.model.MigrationSummary
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import com.kintmin.domain.device.model.DeviceMemory
import com.kintmin.domain.device.repository.DeviceStatusRepository
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.log.AppLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 받는 사람이 기본값으로 받기를 눌렀다 — 이름이 같은 플레이리스트는 합친다. */
private val ACCEPT: suspend (MigrationPreview) -> MigrationChoice? = { MigrationChoice() }

class ImportMigrationDataUseCaseTest {

    private val endpoint = MigrationEndpoint("192.168.0.2", 52847)
    private val playlistRepository = mockk<PlaylistRepository> {
        coEvery { ensureSystemPlaylists() } returns Result.success(Unit)
    }
    private val audioTrackRepository = mockk<AudioTrackRepository> {
        coEvery { updateShouldInsertAtTopOnDownload(any()) } returns Result.success(Unit)
        coEvery { updatePlaylistIdOnDownload(any()) } returns Result.success(Unit)
    }
    private val audioMediaRepository = mockk<AudioMediaRepository> {
        coEvery { deleteFileAtFullPath(any()) } returns Result.success(Unit)
    }
    private val appLog = mockk<AppLog>(relaxed = true)
    private val deviceStatusRepository = mockk<DeviceStatusRepository> {
        every { getSystemMemory() } returns Result.success(DeviceMemory(0, false, availableStorage = 5_000))
    }
    private val targetSystem = listOf(
        MigrationPlaylist(1, "전체", "", null, 0, PlaylistType.TOTAL, 0),
        MigrationPlaylist(2, "미분류", "", null, 0, PlaylistType.UNCATEGORIZED, 0),
        MigrationPlaylist(3, "즐겨찾기", "", null, 0, PlaylistType.FAVORITE, 0),
    )
    private val emptyTarget = MigrationSnapshot(emptyList(), targetSystem, emptyList(), emptyList(), emptyList())

    private fun audio(id: Int, source: String, audioFile: String, edited: String? = null) = MigrationAudioMedia(
        id = id, source = source, name = "곡$id", artist = "", description = "", rawAudioDurationSeconds = 1,
        audioFile = MigrationAudioFile.App(audioFile), imageFileName = null, lyricFileName = null, tjKaraokeNumber = null,
        editedAudioFileName = edited, editedAudioDurationSeconds = edited?.let { 1 }, createdTimeMillis = id.toLong(),
    )

    private fun entry(name: String, size: Long = 10) =
        MigrationFileEntry(MigrationFile(MigrationFileKind.AUDIO, name), size)

    private fun export(
        audios: List<MigrationAudioMedia>,
        files: List<MigrationFileEntry>,
        playlists: List<MigrationPlaylist> = emptyList(),
        settings: MigrationDownloadSettings? = null,
        tracks: List<MigrationTrack> = emptyList(),
        editProjects: List<MigrationEditProject> = emptyList(),
    ) = MigrationExport(
        snapshot = MigrationSnapshot(audios, playlists, tracks, editProjects, emptyList()),
        files = files,
        downloadSettings = settings,
    )

    @Test
    fun `기기를 옮기는 전송만 만든 시각을 그대로 둔다`() = runTest {
        val picked = export(listOf(audio(1, "https://youtu.be/a", "a.m4a")), listOf(entry("a.m4a")))
        val pickedRepository = FakeRepository(picked, emptyTarget)
        useCase(pickedRepository)(endpoint, "token", {}, ACCEPT).getOrThrow()
        assertFalse(pickedRepository.appliedPlan!!.keepsOriginalTime)

        val moveRepository = FakeRepository(picked.copy(isDeviceMove = true), emptyTarget)
        useCase(moveRepository)(endpoint, "token", {}, ACCEPT).getOrThrow()
        assertTrue(moveRepository.appliedPlan!!.keepsOriginalTime)
    }

    private fun useCase(repository: DataMigrationRepository) =
        ImportMigrationDataUseCase(repository, playlistRepository, audioTrackRepository, audioMediaRepository, deviceStatusRepository, appLog)

    private class FakeRepository(
        private val export: MigrationExport,
        private val target: MigrationSnapshot,
        /** 이 이름의 파일은 그 파일만 받을 수 없다. */
        private val unavailableFiles: Set<String> = emptySet(),
        /** 이 이름의 파일을 받다가 연결이 끊긴다. */
        private val disconnectAt: String? = null,
        private val failClearStaging: Boolean = false,
        /** 반영이 커밋된 직후, 돌아오기 전에 부른다. */
        private val afterApplyCommitted: () -> Unit = {},
    ) : DataMigrationRepository {
        val calls = mutableListOf<String>()
        val staged = mutableListOf<String>()
        var appliedPlan: MigrationPlan? = null

        override suspend fun exportData(scope: MigrationScope) = error("받는 쪽에서 부르지 않는다")
        override suspend fun resolveFilePath(file: MigrationFile) = error("받는 쪽에서 부르지 않는다")
        override suspend fun fetchSnapshot() = Result.success(target).also { calls += "fetchSnapshot" }
        override fun isPlayableAudioFile(fileName: String) = !fileName.endsWith(".webm")
        override suspend fun pair(endpoint: MigrationEndpoint, code: String) = error("쓰지 않는다")
        override suspend fun fetchRemoteExport(endpoint: MigrationEndpoint, token: String) =
            Result.success(export).also { calls += "fetchRemoteExport" }

        override suspend fun stageFile(
            area: MigrationStagingArea,
            endpoint: MigrationEndpoint,
            token: String,
            entry: MigrationFileEntry,
            onReceived: (Long) -> Unit,
        ): Result<Unit> {
            check(area == MigrationStagingArea.TRANSFER)
            calls += "stage"
            val name = entry.file.name
            if (name == disconnectAt) return Result.failure(IllegalStateException("끊김"))
            if (name in unavailableFiles) return Result.failure(MigrationFileUnavailableException(name))
            staged += name
            onReceived(entry.size / 2)
            return Result.success(Unit)
        }

        // 실제 구현처럼 다른 디스패처에서 돌아온다. 돌아오는 자리에서 취소가 드러난다.
        override suspend fun applyPlan(area: MigrationStagingArea, plan: MigrationPlan) = withContext(Dispatchers.Default) {
            check(area == MigrationStagingArea.TRANSFER)
            calls += "apply"
            appliedPlan = plan
            afterApplyCommitted()
            Result.success(MigrationApplyResult(plan.newPlaylists.associate { it.id to it.id + 1000 }))
        }

        override suspend fun stageLocalFile(area: MigrationStagingArea, fileFullPath: String, file: MigrationFile) = error("이전에서 부르지 않는다")
        override suspend fun stageText(area: MigrationStagingArea, file: MigrationFile, text: String) = error("이전에서 부르지 않는다")
        override suspend fun matchDeviceAudio(area: MigrationStagingArea, deviceAudio: MigrationAudioFile.Device) = error("이전에서 부르지 않는다")
        override suspend fun computeDeviceAudioSha256(uri: String) = error("이전에서 부르지 않는다")
        override suspend fun fetchStagedFiles(area: MigrationStagingArea) = error("이전에서 부르지 않는다")

        override suspend fun clearStaleStaging(area: MigrationStagingArea, idleSinceMillis: Long) = error("이전에서 부르지 않는다")

        override suspend fun clearStaging(area: MigrationStagingArea): Result<Unit> {
            check(area == MigrationStagingArea.TRANSFER)
            calls += "clear"
            return if (failClearStaging) Result.failure(IllegalStateException("디스크 오류")) else Result.success(Unit)
        }
        override suspend fun notifyFinished(endpoint: MigrationEndpoint, token: String, summary: MigrationSummary) =
            Result.success(Unit).also { calls += "finish" }

        override suspend fun notifyDeclined(endpoint: MigrationEndpoint, token: String) =
            Result.success(Unit).also { calls += "decline" }
    }

    @Test
    fun `새 곡의 파일만 받아 둔 뒤 반영하고 단계를 순서대로 알린다`() = runTest {
        val repository = FakeRepository(
            export = export(
                audios = listOf(audio(101, "https://youtu.be/new", "new.m4a"), audio(102, "https://youtu.be/old", "old.m4a")),
                files = listOf(entry("new.m4a", 100), entry("old.m4a", 50)),
            ),
            target = emptyTarget.copy(audioMedias = listOf(audio(7, "https://www.youtube.com/watch?v=old", "mine.m4a"))),
        )
        val progress = mutableListOf<MigrationProgress>()

        val summary = useCase(repository)(endpoint, "t", progress::add, ACCEPT).getOrThrow()

        assertEquals(listOf("new.m4a"), repository.staged)
        assertEquals(listOf("stage", "apply", "clear", "finish"), repository.calls.filter { it in setOf("stage", "apply", "clear", "finish") })
        assertEquals(listOf(101), repository.appliedPlan?.newAudioMedias?.map { it.id })
        assertEquals(1, summary.newAudioMediaCount)
        assertTrue(summary.failures.isEmpty())
        assertEquals(
            listOf(MigrationStage.PLANNING, MigrationStage.REDOWNLOAD, MigrationStage.TRANSFER, MigrationStage.APPLY),
            progress.map { it.stage }.distinct(),
        )
    }

    @Test
    fun `비밀을 받지 않기로 하면 비밀 플레이리스트와 거기에만 담긴 곡은 파일도 받지 않는다`() = runTest {
        val repository = FakeRepository(
            export = export(
                audios = listOf(audio(101, "https://youtu.be/a", "a.m4a"), audio(102, "https://youtu.be/b", "b.m4a")),
                files = listOf(entry("a.m4a"), entry("b.m4a")),
                playlists = listOf(
                    MigrationPlaylist(14, "운동할 때", "", null, 1, PlaylistType.USER, 0),
                    MigrationPlaylist(15, "나만 듣는 곡", "", null, 2, PlaylistType.SECRET, 0),
                ),
                tracks = listOf(MigrationTrack(14, 101, 1), MigrationTrack(15, 102, 1)),
            ),
            target = emptyTarget,
        )

        val result = useCase(repository)(endpoint, "t", {}) { MigrationChoice(includesSecret = false) }

        assertTrue(result.isSuccess)
        assertEquals(listOf("a.m4a"), repository.staged)
        assertEquals(listOf(101), repository.appliedPlan?.newAudioMedias?.map { it.id })
        assertEquals(listOf(14), repository.appliedPlan?.newPlaylists?.map { it.id })
    }

    @Test
    fun `확인 화면에 비밀을 받을 때와 받지 않을 때의 받을 용량과 남은 공간을 알린다`() = runTest {
        val repository = FakeRepository(
            export = export(
                audios = listOf(audio(101, "https://youtu.be/a", "a.m4a"), audio(102, "https://youtu.be/b", "b.m4a")),
                files = listOf(entry("a.m4a", 300), entry("b.m4a", 700)),
                playlists = listOf(
                    MigrationPlaylist(14, "운동할 때", "", null, 1, PlaylistType.USER, 0),
                    MigrationPlaylist(15, "나만 듣는 곡", "", null, 2, PlaylistType.SECRET, 0),
                ),
                tracks = listOf(MigrationTrack(14, 101, 1), MigrationTrack(15, 102, 1)),
            ),
            target = emptyTarget,
        )
        var seen: MigrationPreview? = null

        useCase(repository)(endpoint, "t", {}) { preview -> seen = preview; null }

        assertEquals(1_000L, seen?.receiveBytesWithSecret)
        assertEquals(300L, seen?.receiveBytesWithoutSecret)
        assertEquals(5_000L, seen?.availableStorageBytes)
    }

    @Test
    fun `합치지 않는 기본 상태에서 새로 생길 플레이리스트의 커버 이미지도 받을 용량에 든다`() = runTest {
        val repository = FakeRepository(
            export = export(
                audios = listOf(audio(101, "https://youtu.be/a", "a.m4a")),
                files = listOf(
                    entry("a.m4a", 300),
                    MigrationFileEntry(MigrationFile(MigrationFileKind.IMAGE, "cover.jpg"), 500),
                ),
                playlists = listOf(MigrationPlaylist(14, "운동할 때", "", "cover.jpg", 1, PlaylistType.USER, 0)),
                tracks = listOf(MigrationTrack(14, 101, 1)),
            ),
            // 받는 기기에 같은 이름·종류가 이미 있다 — 합치기를 켜면 커버를 받지 않는다.
            target = emptyTarget.copy(
                playlists = targetSystem + MigrationPlaylist(9, "운동할 때", "", null, 1, PlaylistType.USER, 0),
            ),
        )
        var seen: MigrationPreview? = null

        useCase(repository)(endpoint, "t", {}) { preview -> seen = preview; null }

        assertEquals(800L, seen?.receiveBytesWithSecret)
    }

    @Test
    fun `확인 화면에서 받지 않기로 하면 파일을 받지 않고 끝낸다`() = runTest {
        val repository = FakeRepository(
            export = export(
                audios = listOf(audio(101, "https://youtu.be/new", "new.m4a")),
                files = listOf(entry("new.m4a", 100)),
                playlists = listOf(MigrationPlaylist(14, "운동할 때", "", null, 1, PlaylistType.USER, 0)),
            ),
            target = emptyTarget,
        )
        var seen: MigrationPreview? = null

        val result = useCase(repository)(endpoint, "t", {}) { preview ->
            seen = preview
            null
        }

        assertTrue(result.exceptionOrNull() is MigrationDeclinedException)
        assertEquals(listOf("fetchRemoteExport", "fetchSnapshot", "decline"), repository.calls)
        assertTrue(repository.staged.isEmpty())
        assertEquals(1, seen?.newAudioMediaCount)
        assertEquals(listOf("운동할 때"), seen?.playlists?.map { it.name })
        assertFalse(seen?.playlists?.first()?.isConflicting ?: true)
    }

    @Test
    fun `보내는 기기에 음원 파일이 없는 새 곡은 실패로 알리고 이미 있는 곡은 알리지 않는다`() = runTest {
        val repository = FakeRepository(
            export = export(
                audios = listOf(
                    audio(101, "s1", "../evil.m4a"),
                    audio(102, "s2", "missing.m4a"),
                    audio(103, "https://youtu.be/mine", "gone.m4a"),
                ),
                files = listOf(entry("../evil.m4a")),
            ),
            target = emptyTarget.copy(audioMedias = listOf(audio(7, "https://youtu.be/mine", "mine.m4a"))),
        )

        val summary = useCase(repository)(endpoint, "t", {}, ACCEPT).getOrThrow()

        assertTrue(repository.staged.isEmpty())
        assertTrue(repository.appliedPlan!!.newAudioMedias.isEmpty())
        assertEquals(
            listOf(
                MigrationFailure("곡101", MigrationFailureReason.MISSING_ON_SENDER),
                MigrationFailure("곡102", MigrationFailureReason.MISSING_ON_SENDER),
            ),
            summary.failures,
        )
        // 보내는 기기에 파일이 없으니 다시 해도 같다 — 다시 할 수 있는 곡으로 보이면 헛수고를 시킨다.
        assertTrue(summary.failures.none { it.isRetryable })
    }

    @Test
    fun `재생할 수 없는 유튜브 곡은 다시 받고 그 밖의 곡은 실패 사유와 함께 뺀다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        coEvery { audioMediaRepository.downloadAudioFile("https://youtu.be/yt") } returns
            Result.success(DownloadedAudioFile("re.m4a", "/audios/re.m4a", durationSeconds = 42))
        coEvery { audioMediaRepository.downloadAudioFile("https://youtu.be/fail") } returns
            Result.failure(IllegalStateException("m4a 없음"))
        val repository = FakeRepository(
            export = export(
                audios = listOf(
                    audio(101, "https://youtu.be/yt", "yt.webm"),
                    audio(102, "fileShare://sha256/x", "x.webm"),
                    audio(103, "https://youtu.be/fail", "fail.webm"),
                    audio(104, "https://youtu.be/ok", "ok.m4a"),
                ),
                files = listOf(entry("yt.webm"), entry("x.webm"), entry("fail.webm"), entry("ok.m4a")),
            ),
            target = emptyTarget,
        )
        val progress = mutableListOf<MigrationProgress>()

        val summary = useCase(repository)(endpoint, "t", progress::add, ACCEPT).getOrThrow()

        assertEquals(listOf("ok.m4a"), repository.staged)
        val applied = repository.appliedPlan!!.newAudioMedias
        assertEquals(listOf(101, 104), applied.map { it.id })
        assertEquals(MigrationAudioFile.App("re.m4a"), applied.first { it.id == 101 }.audioFile)
        assertEquals(42L, applied.first { it.id == 101 }.rawAudioDurationSeconds)
        assertEquals(1, summary.redownloadedCount)
        assertEquals(
            setOf(
                MigrationFailure("곡102", MigrationFailureReason.UNSUPPORTED_FORMAT),
                MigrationFailure("곡103", MigrationFailureReason.REDOWNLOAD_FAILED, DownloadFailureCause.UNKNOWN),
            ),
            summary.failures.toSet(),
        )
        assertTrue(MigrationProgress(MigrationStage.REDOWNLOAD, 2, 2) in progress)
    }

    @Test
    fun `그 파일만 받을 수 없으면 그 곡만 빼고 나머지는 반영한다`() = runTest {
        val repository = FakeRepository(
            export = export(
                audios = listOf(audio(101, "s1", "a.m4a"), audio(102, "s2", "b.m4a")),
                files = listOf(entry("a.m4a"), entry("b.m4a")),
            ),
            target = emptyTarget,
            unavailableFiles = setOf("a.m4a"),
        )

        val summary = useCase(repository)(endpoint, "t", {}, ACCEPT).getOrThrow()

        assertEquals(listOf(102), repository.appliedPlan!!.newAudioMedias.map { it.id })
        assertTrue(repository.appliedPlan!!.requiredFiles.none { it.name == "a.m4a" })
        assertEquals(listOf(MigrationFailure("곡101", MigrationFailureReason.TRANSFER_FAILED)), summary.failures)
        // 목록에는 있던 파일이라 다시 하면 새 목록으로 받을 수 있다.
        assertTrue(summary.failures.all { it.isRetryable })
    }

    @Test
    fun `편집본만 받을 수 없으면 곡은 원본으로 들어간다`() = runTest {
        val repository = FakeRepository(
            export = export(
                audios = listOf(audio(101, "s1", "a.m4a", edited = "a-edit.m4a")),
                files = listOf(entry("a.m4a"), entry("a-edit.m4a")),
                editProjects = listOf(MigrationEditProject(101, "{}")),
            ),
            target = emptyTarget,
            unavailableFiles = setOf("a-edit.m4a"),
        )

        val summary = useCase(repository)(endpoint, "t", {}, ACCEPT).getOrThrow()

        val applied = repository.appliedPlan!!.newAudioMedias.single()
        assertNull(applied.editedAudioFileName)
        assertNull(applied.editedAudioDurationSeconds)
        assertEquals(listOf(MigrationEditProject(101, "{}")), repository.appliedPlan!!.editProjects)
        assertTrue(summary.failures.isEmpty())
    }

    @Test
    fun `연결이 끊기면 반영하지 않고 멈추며 다시 받은 파일을 지운다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        coEvery { audioMediaRepository.downloadAudioFile(any()) } returns
            Result.success(DownloadedAudioFile("re.m4a", "/audios/re.m4a", durationSeconds = 42))
        val repository = FakeRepository(
            export = export(
                audios = listOf(audio(101, "https://youtu.be/yt", "yt.webm"), audio(102, "s2", "b.m4a")),
                files = listOf(entry("yt.webm"), entry("b.m4a")),
            ),
            target = emptyTarget,
            disconnectAt = "b.m4a",
        )

        val result = useCase(repository)(endpoint, "t", {}, ACCEPT)

        assertTrue(result.isFailure)
        assertTrue("apply" !in repository.calls)
        assertTrue("clear" !in repository.calls)
        assertTrue("finish" !in repository.calls)
        coVerify { audioMediaRepository.deleteFileAtFullPath("/audios/re.m4a") }
    }

    @Test
    fun `반영이 끝난 뒤의 정리 실패는 결과를 되돌리지 않고 다시 받은 파일도 지우지 않는다`() = runTest {
        coEvery { audioMediaRepository.downloadAudioFile(any()) } returns
            Result.success(DownloadedAudioFile("re.m4a", "/audios/re.m4a", durationSeconds = 42))
        val repository = FakeRepository(
            export = export(listOf(audio(101, "https://youtu.be/yt", "yt.webm")), listOf(entry("yt.webm"))),
            target = emptyTarget,
            failClearStaging = true,
        )

        val result = useCase(repository)(endpoint, "t", {}, ACCEPT)

        assertTrue(result.isSuccess)
        assertTrue("apply" in repository.calls)
        coVerify(exactly = 0) { audioMediaRepository.deleteFileAtFullPath(any()) }
    }

    @Test
    fun `취소는 실패로 기록하지 않고 그대로 올리며 다시 받은 파일은 지운다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        coEvery { audioMediaRepository.downloadAudioFile("https://youtu.be/a") } returns
            Result.success(DownloadedAudioFile("re.m4a", "/audios/re.m4a", durationSeconds = 42))
        coEvery { audioMediaRepository.downloadAudioFile("https://youtu.be/b") } throws CancellationException("나가기")
        val repository = FakeRepository(
            export = export(
                listOf(audio(101, "https://youtu.be/a", "a.webm"), audio(102, "https://youtu.be/b", "b.webm")),
                listOf(entry("a.webm"), entry("b.webm")),
            ),
            target = emptyTarget,
        )

        val thrown = runCatching { useCase(repository)(endpoint, "t", {}, ACCEPT) }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
        assertTrue("apply" !in repository.calls)
        coVerify { audioMediaRepository.deleteFileAtFullPath("/audios/re.m4a") }
    }

    @Test
    fun `반영이 커밋된 직후 취소돼도 다시 받은 파일은 지우지 않는다`() = runTest {
        coEvery { audioMediaRepository.downloadAudioFile(any()) } returns
            Result.success(DownloadedAudioFile("re.m4a", "/audios/re.m4a", durationSeconds = 42))
        lateinit var job: Job
        val repository = FakeRepository(
            export = export(listOf(audio(101, "https://youtu.be/yt", "yt.webm")), listOf(entry("yt.webm"))),
            target = emptyTarget,
            afterApplyCommitted = { job.cancel() },
        )

        job = launch { useCase(repository)(endpoint, "t", {}, ACCEPT) }
        job.join()

        assertTrue(job.isCancelled)
        assertTrue("apply" in repository.calls)
        coVerify(exactly = 0) { audioMediaRepository.deleteFileAtFullPath(any()) }
    }

    @Test
    fun `같은 곡의 다른 행에 파일이 있으면 파일 없는 행은 실패로 알리지 않는다`() = runTest {
        val repository = FakeRepository(
            export = export(
                audios = listOf(audio(101, "https://youtu.be/same", "gone.m4a"), audio(102, "https://youtu.be/same", "here.m4a")),
                files = listOf(entry("here.m4a")),
            ),
            target = emptyTarget,
        )

        val summary = useCase(repository)(endpoint, "t", {}, ACCEPT).getOrThrow()

        assertTrue(summary.failures.isEmpty())
        assertEquals(1, summary.newAudioMediaCount)
    }

    @Test
    fun `다운로드 설정을 옮기고 대상 플레이리스트는 받는 쪽 id 로 바꾼다`() = runTest {
        val sourcePlaylists = listOf(
            MigrationPlaylist(11, "전체", "", null, 0, PlaylistType.TOTAL, 0),
            MigrationPlaylist(12, "미분류", "", null, 0, PlaylistType.UNCATEGORIZED, 0),
            MigrationPlaylist(13, "즐겨찾기", "", null, 0, PlaylistType.FAVORITE, 0),
            MigrationPlaylist(14, "새 목록", "", null, 1, PlaylistType.USER, 0),
            MigrationPlaylist(15, "있는 목록", "", null, 2, PlaylistType.USER, 0),
        )
        val target = emptyTarget.copy(
            playlists = targetSystem + MigrationPlaylist(7, "있는 목록", "", null, 1, PlaylistType.USER, 0),
        )
        suspend fun runWith(settings: MigrationDownloadSettings) = useCase(
            FakeRepository(export(emptyList(), emptyList(), sourcePlaylists, settings), target),
        )(endpoint, "t", {}, ACCEPT).getOrThrow()

        runWith(MigrationDownloadSettings(shouldInsertAtTop = true, playlistId = 14))
        coVerify { audioTrackRepository.updateShouldInsertAtTopOnDownload(true) }
        coVerify { audioTrackRepository.updatePlaylistIdOnDownload(1014) }

        runWith(MigrationDownloadSettings(shouldInsertAtTop = false, playlistId = 15))
        coVerify { audioTrackRepository.updatePlaylistIdOnDownload(7) }

        runWith(MigrationDownloadSettings(shouldInsertAtTop = false, playlistId = null))
        coVerify { audioTrackRepository.updatePlaylistIdOnDownload(2) }
    }

    @Test
    fun `다운로드 대상이 비밀 플레이리스트면 미분류로 둔다`() = runTest {
        val sourcePlaylists = listOf(
            MigrationPlaylist(11, "전체", "", null, 0, PlaylistType.TOTAL, 0),
            MigrationPlaylist(12, "미분류", "", null, 0, PlaylistType.UNCATEGORIZED, 0),
            MigrationPlaylist(13, "즐겨찾기", "", null, 0, PlaylistType.FAVORITE, 0),
            MigrationPlaylist(16, "새 비밀", "", null, 1, PlaylistType.SECRET, 0),
            MigrationPlaylist(17, "있는 비밀", "", null, 2, PlaylistType.SECRET, 0),
        )
        val target = emptyTarget.copy(
            playlists = targetSystem + MigrationPlaylist(8, "있는 비밀", "", null, 1, PlaylistType.SECRET, 0),
        )
        suspend fun runWith(playlistId: Int) = useCase(
            FakeRepository(export(emptyList(), emptyList(), sourcePlaylists, MigrationDownloadSettings(false, playlistId)), target),
        )(endpoint, "t", {}, ACCEPT).getOrThrow()

        runWith(16)
        runWith(17)

        coVerify(exactly = 2) { audioTrackRepository.updatePlaylistIdOnDownload(2) }
    }

    @Test
    fun `설정이 없는 manifest 면 받는 기기 설정을 건드리지 않는다`() = runTest {
        useCase(FakeRepository(export(emptyList(), emptyList()), emptyTarget))(endpoint, "t", {}, ACCEPT).getOrThrow()

        coVerify(exactly = 0) { audioTrackRepository.updateShouldInsertAtTopOnDownload(any()) }
        coVerify(exactly = 0) { audioTrackRepository.updatePlaylistIdOnDownload(any()) }
    }

    @Test
    fun `얹은 음원을 받지 못한 프로젝트는 그 레이어만 끊어 들이고, 다 가져온 것으로 알리지 않는다`() = runTest {
        fun project(createdTime: Long, vararg materials: MelodyMaterial) = MigrationMelodyProject(
            name = "멜로디 $createdTime",
            score = MelodyScore(layers = materials.map { MelodyAudioLayer.initial(it, 1_000) }),
            createdTimeMillis = createdTime, changedTimeMillis = 1, savedTimeMillis = null, audioMediaId = null,
        )
        fun material(name: String) = MigrationFile(MigrationFileKind.MELODY_MATERIAL, name)
        val received = MelodyMaterial.CopiedAudio("a.mp3", "받은 것")
        val failed = MelodyMaterial.CopiedAudio("b.mp3", "받다 실패한 것")
        val sent = export(
            audios = listOf(audio(101, "s1", "a.m4a")),
            files = listOf(entry("a.m4a"), MigrationFileEntry(material("a.mp3"), 10), MigrationFileEntry(material("b.mp3"), 10)),
            playlists = targetSystem,
        )
        val export = sent.copy(
            snapshot = sent.snapshot.copy(
                melodyProjects = listOf(project(1, received, failed), project(2, MelodyMaterial.DeviceAudio("content://1", "읽지 못한 것")), project(3, received)),
                // 보내는 기기에 그림이 없어 목록에 오르지 않았다.
                audioMediaThumbnailEdits = listOf(MigrationThumbnailEdit(101, "{}", listOf("gone.webp"))),
            ),
        )
        val repository = FakeRepository(export, emptyTarget, unavailableFiles = setOf("b.mp3"))

        val summary = useCase(repository)(endpoint, "t", {}, ACCEPT).getOrThrow()

        val plan = repository.appliedPlan!!
        assertEquals(
            listOf(project(1, received, failed.disconnected()), project(2, MelodyMaterial.DeviceAudio("", "읽지 못한 것")), project(3, received)),
            plan.melodyProjects.map { it.project },
        )
        assertEquals(setOf(MigrationFile(MigrationFileKind.AUDIO, "a.m4a"), material("a.mp3")), plan.requiredFiles)
        assertEquals(
            listOf(
                MigrationFailure("멜로디 1", MigrationFailureReason.MELODY_MATERIAL_TRANSFER_FAILED),
                MigrationFailure("멜로디 2", MigrationFailureReason.MELODY_MATERIAL_MISSING_ON_SENDER),
            ),
            summary.failures,
        )

        // 다시 시도하면 빠진 파일만 받아 끊긴 레이어를 잇는다.
        val retryTarget = emptyTarget.copy(audioMedias = export.snapshot.audioMedias, melodyProjects = plan.melodyProjects.map { it.project })
        val retry = FakeRepository(export, retryTarget)
        val retrySummary = useCase(retry)(endpoint, "t", {}, ACCEPT).getOrThrow()

        assertEquals(listOf("b.mp3"), retry.staged)
        assertEquals(listOf(failed), retry.appliedPlan!!.melodyProjectFills.single().layers.map { it.material })
        assertEquals(listOf("멜로디 2"), retrySummary.failures.map { it.audioMediaName })
    }
    private fun projectWithSongs(createdTime: Long, vararg audioMediaIds: Int) = MigrationMelodyProject(
        name = "멜로디 $createdTime",
        score = MelodyScore(layers = audioMediaIds.map { MelodyAudioLayer.initial(MelodyMaterial.AppAudio(it), 1_000) }),
        createdTimeMillis = createdTime, changedTimeMillis = 1, savedTimeMillis = null, audioMediaId = null,
    )

    @Test
    fun `이미 있어 바뀌지 않는 프로젝트에만 얹은 곡은 받지 않고, 끊긴 자리를 이을 곡은 받는다`() = runTest {
        val sent = export(
            audios = listOf(audio(101, "s1", "a.m4a"), audio(102, "s2", "b.m4a")),
            files = listOf(entry("a.m4a"), entry("b.m4a")),
        ).let { it.copy(snapshot = it.snapshot.copy(melodyProjects = listOf(projectWithSongs(1, 101), projectWithSongs(2, 102)))) }
        val repository = FakeRepository(
            sent,
            // 1 은 받은 뒤 레이어를 지웠고, 2 는 지난번에 곡을 못 받아 끊겨 있다.
            emptyTarget.copy(melodyProjects = listOf(projectWithSongs(1), projectWithSongs(2, -102))),
        )

        val summary = useCase(repository)(endpoint, "t", {}, ACCEPT).getOrThrow()

        assertEquals(listOf("b.m4a"), repository.staged)
        assertEquals(listOf(102), repository.appliedPlan!!.newAudioMedias.map { it.id })
        assertTrue(summary.failures.isEmpty())
    }

    @Test
    fun `얹은 곡이 오지 않았거나 이 기기의 비밀 곡이면 다 가져온 것으로 알리지 않는다`() = runTest {
        val sent = export(
            audios = listOf(audio(101, "s1", "a.m4a"), audio(102, "s2", "b.m4a")),
            files = listOf(entry("a.m4a"), entry("b.m4a")),
        ).let {
            it.copy(snapshot = it.snapshot.copy(melodyProjects = listOf(projectWithSongs(1, 101), projectWithSongs(2, 102), projectWithSongs(3, 103))))
        }
        val target = emptyTarget.copy(
            audioMedias = listOf(audio(7, "s2", "mine.m4a")),
            playlists = targetSystem + MigrationPlaylist(8, "비밀", "", null, 1, PlaylistType.SECRET, 0),
            tracks = listOf(MigrationTrack(8, 7, 1)),
        )

        val summary = useCase(FakeRepository(sent, target))(endpoint, "t", {}, ACCEPT).getOrThrow()

        assertEquals(
            listOf("멜로디 2", "멜로디 3").map { MigrationFailure(it, MigrationFailureReason.MELODY_SONG_DISCONNECTED) },
            summary.failures,
        )
    }
}
