package com.kintmin.domain.backup.usecase

import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.playlist.model.PlaylistType
import org.junit.Assume.assumeTrue
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.audio_media.rule.DownloadSizeEstimate
import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.model.RestorePreview
import com.kintmin.domain.device_transfer.model.MigrationAnsweredQuestion
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewRestoreUseCaseTest {

    private fun audio(id: Int, source: String, durationSeconds: Long?) = MigrationAudioMedia(
        id = id, source = source, name = "곡$id", artist = "", description = "", rawAudioDurationSeconds = durationSeconds,
        audioFile = MigrationAudioFile.App("$id.m4a"), imageFileName = null, lyricFileName = null, tjKaraokeNumber = null,
        editedAudioFileName = null, editedAudioDurationSeconds = null, createdTimeMillis = id.toLong(),
    )

    private fun snapshot(vararg audios: MigrationAudioMedia) =
        MigrationSnapshot(audios.toList(), emptyList(), emptyList(), emptyList(), emptyList())

    @Test
    fun `같은 곡은 한 번만 세고 이미 있는 곡과 복원할 수 없는 곡을 가른다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        val repository = mockk<DataMigrationRepository> {
            coEvery { fetchSnapshot() } returns Result.success(snapshot(audio(7, "https://www.youtube.com/watch?v=a", 100)))
        }
        val backup = BackupContent(
            snapshot = snapshot(
                audio(1, "https://youtu.be/a", 100),
                audio(2, "https://youtu.be/b", 100),
                audio(3, "https://youtu.be/b?si=x", 100),
                audio(4, "https://youtu.be/c", null),
                audio(5, "content://media/5", 100),
            ),
            downloadSettings = null,
            lyrics = emptyMap(),
            createdAtMillis = 9,
        )

        val preview = PreviewRestoreUseCase(repository)(backup, canLinkDeviceAudio = true).getOrThrow()

        assertEquals(
            RestorePreview(
                createdAtMillis = 9,
                totalCount = 4,
                alreadyOnDeviceCount = 1,
                redownloadCount = 2,
                deviceAudioCount = 0,
                deviceAudioRedownloadableCount = 0,
                notRestorableCount = 1,
                estimatedDownloadBytes = preview.estimatedDownloadBytes,
                answeredQuestionCount = 0,
            ),
            preview,
        )
    }

    @Test
    fun `곡이 없는 백업도 담긴 뮤직랩 기록의 수를 알린다`() = runTest {
        val question = MigrationAnsweredQuestion(1, 1, "ARCADE_MIX", "CHORD_TRIAD", "MAJOR,MINOR", "MAJOR", "MINOR", 900)
        val backup = BackupContent(
            snapshot = snapshot().copy(answeredQuestions = listOf(question, question.copy(answeredAtMillis = 2))),
            downloadSettings = null,
            lyrics = emptyMap(),
            createdAtMillis = 9,
        )

        val preview = PreviewRestoreUseCase(repositoryWith())(backup, canLinkDeviceAudio = true).getOrThrow()

        assertEquals(0, preview.totalCount)
        assertEquals(2, preview.answeredQuestionCount)
    }

    private val deviceAudio = MigrationAudioFile.Device("content://media/external/audio/media/1", "abc")
    private val deviceBackup = BackupContent(
        snapshot = snapshot(
            audio(1, "https://youtu.be/a", 100).copy(audioFile = deviceAudio),
            audio(2, "fileShare://sha256/def", 100).copy(audioFile = deviceAudio.copy(sha256 = "def")),
        ),
        downloadSettings = null,
        lyrics = emptyMap(),
        createdAtMillis = 9,
    )

    private fun repositoryWith(vararg target: MigrationAudioMedia) = mockk<DataMigrationRepository> {
        coEvery { fetchSnapshot() } returns Result.success(snapshot(*target))
    }

    @Test
    fun `기기 파일을 가리키던 곡은 다시 연결할 곡으로 세고 잇지 못하면 받을 곡은 받을 용량에 넣는다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        val preview = PreviewRestoreUseCase(repositoryWith())(deviceBackup, canLinkDeviceAudio = true).getOrThrow()

        assertEquals(2, preview.deviceAudioCount)
        assertEquals(1, preview.deviceAudioRedownloadableCount)
        assertEquals(0, preview.redownloadCount)
        assertEquals(0, preview.notRestorableCount)
        assertEquals(DownloadSizeEstimate.bytesFor(100), preview.estimatedDownloadBytes)
    }

    @Test
    fun `기기 파일에 이을 수 없는 기기에서는 원본 주소로만 가른다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        val preview = PreviewRestoreUseCase(repositoryWith())(deviceBackup, canLinkDeviceAudio = false).getOrThrow()

        assertEquals(0, preview.deviceAudioCount)
        assertEquals(1, preview.redownloadCount)
        assertEquals(1, preview.notRestorableCount)
    }

    @Test
    fun `내용이 같은 기기 곡이 이미 있으면 이미 있는 곡으로 센다`() = runTest {
        val existing = audio(7, "fileShare://sha256/abc", 100).copy(audioFile = deviceAudio.copy(uri = "content://media/external/audio/media/9"))

        val preview = PreviewRestoreUseCase(repositoryWith(existing))(deviceBackup, canLinkDeviceAudio = true).getOrThrow()

        assertEquals(1, preview.alreadyOnDeviceCount)
        assertEquals(1, preview.deviceAudioCount)
    }

    @Test
    fun `들어올 멜로디 프로젝트만 세고, 되돌릴 수 없는 비밀 곡의 프로젝트는 세지 않는다`() = runTest {
        fun project(createdTime: Long, audioMediaId: Int?) = MigrationMelodyProject("멜로디", MelodyScore(), createdTime, createdTime, null, audioMediaId)
        val existing = project(1, null)
        val repository = mockk<DataMigrationRepository> {
            coEvery { fetchSnapshot() } returns Result.success(snapshot().copy(melodyProjects = listOf(existing)))
        }
        val backup = BackupContent(
            snapshot = snapshot(audio(1, "melody://a", 100), audio(2, "melody://b", 100)).copy(
                playlists = listOf(MigrationPlaylist(5, "비밀", "", null, 0, PlaylistType.SECRET, 0)),
                tracks = listOf(MigrationTrack(5, 2, 1)),
                melodyProjects = listOf(existing, project(2, null), project(3, 1), project(4, 2)),
            ),
            downloadSettings = null,
            lyrics = emptyMap(),
            createdAtMillis = 9,
        )

        assertEquals(2, PreviewRestoreUseCase(repository)(backup, canLinkDeviceAudio = true).getOrThrow().melodyProjectCount)
    }
}
