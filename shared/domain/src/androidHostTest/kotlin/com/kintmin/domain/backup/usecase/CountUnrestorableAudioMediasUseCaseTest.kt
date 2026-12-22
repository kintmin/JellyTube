package com.kintmin.domain.backup.usecase

import org.junit.Assume.assumeTrue
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import com.kintmin.domain.playlist.model.PlaylistType
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CountUnrestorableAudioMediasUseCaseTest {

    private fun audio(id: Int, source: String) = MigrationAudioMedia(
        id = id, source = source, name = "곡$id", artist = "", description = "", rawAudioDurationSeconds = 100,
        audioFile = MigrationAudioFile.App("$id.m4a"), imageFileName = null, lyricFileName = null, tjKaraokeNumber = null,
        editedAudioFileName = null, editedAudioDurationSeconds = null, createdTimeMillis = id.toLong(),
    )

    private fun playlist(id: Int, type: PlaylistType) = MigrationPlaylist(id, type.name, "", null, id, type, 0)

    @Test
    fun `원본이 유튜브가 아닌 곡만 한 번씩 세고 비밀 곡도 넣는다`() = runTest {
        assumeTrue(EditionFeatures.YOUTUBE)
        val snapshot = MigrationSnapshot(
            audioMedias = listOf(
                audio(1, "https://youtu.be/a"),
                audio(2, "content://media/2"),
                audio(3, "content://media/2"),
                audio(4, "content://media/4"),
                audio(5, "content://media/5"),
            ),
            playlists = listOf(playlist(10, PlaylistType.TOTAL), playlist(20, PlaylistType.SECRET_TOTAL)),
            tracks = listOf(
                MigrationTrack(10, 1, 0),
                MigrationTrack(10, 2, 1),
                MigrationTrack(10, 3, 2),
                MigrationTrack(10, 4, 3),
                MigrationTrack(20, 5, 0),
            ),
            editProjects = emptyList(),
            steps = emptyList(),
        )
        val repository = mockk<DataMigrationRepository> { coEvery { fetchSnapshot() } returns Result.success(snapshot) }

        assertEquals(3, CountUnrestorableAudioMediasUseCase(repository)().getOrThrow())
    }
}
