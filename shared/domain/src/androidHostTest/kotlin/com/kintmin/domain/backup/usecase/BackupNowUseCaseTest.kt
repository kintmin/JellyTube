package com.kintmin.domain.backup.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.model.BackupFailureReason
import com.kintmin.domain.backup.model.BackupFolder
import com.kintmin.domain.backup.model.BackupFolderNotRegisteredException
import com.kintmin.domain.backup.model.BackupFolderUnavailableException
import com.kintmin.domain.backup.model.BackupOutcome
import com.kintmin.domain.backup.model.BackupStatus
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.device_transfer.model.MigrationAnsweredQuestion
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationCustomPractice
import com.kintmin.domain.device_transfer.model.MigrationDownloadSettings
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.log.AppLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupNowUseCaseTest {

    private val folder = BackupFolder("content://tree/1", "Download")
    private val written = slot<BackupContent>()
    private val backupRepository = mockk<BackupRepository> {
        every { getStatusFlow() } returns flowOf(BackupStatus(folder, null, null, null))
        coEvery { write(capture(written)) } returns Result.success(100)
        coEvery { recordSuccess(any(), any()) } returns Result.success(Unit)
        coEvery { recordFailure(any(), any()) } returns Result.success(Unit)
        coEvery { resetBackupNoticeShown() } returns Result.success(Unit)
    }
    private val dataMigrationRepository = mockk<DataMigrationRepository> {
        coEvery { resolveFilePath(any()) } answers { Result.success("/lyrics/${firstArg<MigrationFile>().name}") }
    }
    private val audioMediaRepository = mockk<AudioMediaRepository> {
        coEvery { getLyrics("/lyrics/l1.lrc") } returns Result.success("가사")
        coEvery { getLyrics("/lyrics/gone.lrc") } returns Result.failure(IllegalStateException("없음"))
    }
    private val audioTrackRepository = mockk<AudioTrackRepository> {
        every { getShouldInsertAtTopOnDownloadFlow() } returns flowOf(true)
        every { getPlaylistIdOnDownloadFlow() } returns flowOf(5)
    }
    private val appLog = mockk<AppLog>(relaxed = true)
    private val useCase = BackupNowUseCase(
        backupRepository, dataMigrationRepository, audioMediaRepository, audioTrackRepository,
        RecordBackupFailureUseCase(backupRepository), appLog,
    )

    private fun audio(id: Int, lyric: String? = null) = MigrationAudioMedia(
        id = id, source = "https://youtu.be/$id", name = "곡$id", artist = "", description = "", rawAudioDurationSeconds = 1,
        audioFile = MigrationAudioFile.App("$id.m4a"), imageFileName = null, lyricFileName = lyric, tjKaraokeNumber = null,
        editedAudioFileName = null, editedAudioDurationSeconds = null, createdTimeMillis = id.toLong(),
    )

    private fun snapshot(vararg audios: MigrationAudioMedia) =
        MigrationSnapshot(audios.toList(), emptyList(), emptyList(), emptyList(), emptyList())

    @Test
    fun `음원도 뮤직랩의 기록과 연습도 없으면 쓰지 않는다`() = runTest {
        coEvery { dataMigrationRepository.fetchSnapshot() } returns Result.success(snapshot())

        assertEquals(BackupOutcome.SKIPPED_EMPTY, useCase(1_000).getOrThrow())
        coVerify(exactly = 0) { backupRepository.write(any()) }
        coVerify(exactly = 0) { backupRepository.recordSuccess(any(), any()) }
    }

    @Test
    fun `음원이 없어도 뮤직랩의 기록이나 직접 만든 연습이 있으면 쓴다`() = runTest {
        val question = MigrationAnsweredQuestion(1, 1, "ARCADE_MIX", "CHORD_TRIAD", "MAJOR,MINOR", "MAJOR", "MINOR", 900)
        val practice = MigrationCustomPractice(1, "연습 1", "MAJOR_DEGREE", "0,4", level = null, listenLimit = null, questionCount = 10)
        val snapshots = listOf(
            snapshot().copy(answeredQuestions = listOf(question)),
            snapshot().copy(customPractices = listOf(practice)),
        )

        snapshots.forEach { snapshot ->
            coEvery { dataMigrationRepository.fetchSnapshot() } returns Result.success(snapshot)

            assertEquals(BackupOutcome.WRITTEN, useCase(1_000).getOrThrow())
            assertEquals(snapshot, written.captured.snapshot)
        }
    }

    @Test
    fun `읽히는 가사와 다운로드 설정을 담아 쓰고 성공을 적는다`() = runTest {
        coEvery { dataMigrationRepository.fetchSnapshot() } returns
            Result.success(snapshot(audio(1, lyric = "l1.lrc"), audio(2, lyric = "gone.lrc"), audio(3)))

        assertEquals(BackupOutcome.WRITTEN, useCase(1_000).getOrThrow())
        assertEquals(mapOf("l1.lrc" to "가사"), written.captured.lyrics)
        assertEquals(MigrationDownloadSettings(shouldInsertAtTop = true, playlistId = 5), written.captured.downloadSettings)
        assertEquals(1_000L, written.captured.createdAtMillis)
        assertNull(written.captured.installId)
        coVerify { backupRepository.recordSuccess(1_000, 100) }
    }

    @Test
    fun `폴더에 접근할 수 없으면 그 사유로 실패를 적는다`() = runTest {
        coEvery { dataMigrationRepository.fetchSnapshot() } returns Result.success(snapshot(audio(1)))
        coEvery { backupRepository.write(any()) } returns Result.failure(BackupFolderUnavailableException())

        assertTrue(useCase(1_000).exceptionOrNull() is BackupFolderUnavailableException)
        coVerify { backupRepository.recordFailure(1_000, BackupFailureReason.FOLDER_UNAVAILABLE) }
        coVerify(exactly = 0) { backupRepository.recordSuccess(any(), any()) }
    }

    @Test
    fun `폴더를 고르지 않았으면 쓰지 않는다`() = runTest {
        every { backupRepository.getStatusFlow() } returns flowOf(BackupStatus(null, null, null, null))

        assertTrue(useCase(1_000).exceptionOrNull() is BackupFolderNotRegisteredException)
    }

    @Test
    fun `멜로디 프로젝트만 있어도 쓰고, 얹은 기기 음원은 읽히는 것의 해시를 함께 담는다`() = runTest {
        val project = MigrationMelodyProject(
            name = "새 멜로디",
            score = MelodyScore(layers = listOf("content://1", "content://gone").map { MelodyAudioLayer.initial(MelodyMaterial.DeviceAudio(it, "녹음"), 1_000) }),
            createdTimeMillis = 1, changedTimeMillis = 1, savedTimeMillis = null, audioMediaId = null,
        )
        coEvery { dataMigrationRepository.fetchSnapshot() } returns Result.success(snapshot().copy(melodyProjects = listOf(project)))
        coEvery { dataMigrationRepository.computeDeviceAudioSha256("content://1") } returns Result.success("abc")
        coEvery { dataMigrationRepository.computeDeviceAudioSha256("content://gone") } returns Result.failure(Exception())

        assertEquals(BackupOutcome.WRITTEN, useCase(1_000).getOrThrow())

        coVerify { backupRepository.write(match { it.snapshot.melodyProjects == listOf(project) && it.melodyDeviceAudioSha256 == mapOf("content://1" to "abc") }) }
    }
}
