package com.kintmin.domain.backup

import com.kintmin.domain.backup.usecase.CountUnrestorableAudioMediasUseCase
import com.kintmin.domain.data_migration.model.MigrationAudioMedia
import com.kintmin.domain.data_migration.model.MigrationPlaylist
import com.kintmin.domain.data_migration.model.MigrationSnapshot
import com.kintmin.domain.data_migration.model.MigrationTrack
import com.kintmin.domain.data_migration.repository.DataMigrationRepository
import com.kintmin.domain.playlist.model.PlaylistType
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CountUnrestorableAudioMediasUseCaseTest {

    private fun audio(id: Int, source: String) = MigrationAudioMedia(
        id = id, source = source, name = "곡$id", artist = "", description = "", rawAudioDurationSeconds = 100,
        audioFileName = "$id.m4a", imageFileName = null, lyricFileName = null, tjKaraokeNumber = null,
        editedAudioFileName = null, editedAudioDurationSeconds = null, createdTimeMillis = id.toLong(),
    )

    private fun playlist(id: Int, type: PlaylistType) = MigrationPlaylist(id, type.name, "", null, id, type, 0)

    @Test
    fun `원본이 유튜브가 아닌 곡만 한 번씩 세고 비밀 곡은 넣지 않는다`() = runTest {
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

        assertEquals(2, CountUnrestorableAudioMediasUseCase(repository)().getOrThrow())
    }
}
