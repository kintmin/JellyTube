package com.kintmin.data.local_db

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.device_transfer.rule.MigrationPlanner
import com.kintmin.domain.playlist.model.PlaylistType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * v1 백업에는 '비밀 전체' 가 없고 비밀 곡도 '전체' 에 담겼다. 옛 모양을 고쳐 읽는 단계가 없어 복원의
 * 적용 단계가 격리를 다시 세워야 한다. 실기기/에뮬레이터에서 실행한다(Room + BundledSQLiteDriver).
 */
@RunWith(AndroidJUnit4::class)
class OldBackupSecretIsolationTest {

    private lateinit var db: JellyTubeDatabase
    private lateinit var facade: AudioMediaFacade

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder<JellyTubeDatabase>(context = ApplicationProvider.getApplicationContext())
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
            melodyProjectDao = db.melodyProjectDao(),
            earTrainingRecordDao = db.earTrainingRecordDao(),
            customPracticeDao = db.customPracticeDao(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun audio(id: Int, name: String) = MigrationAudioMedia(
        id = id, source = "https://youtu.be/$name", name = name, artist = "", description = "",
        rawAudioDurationSeconds = 10, audioFile = MigrationAudioFile.App("$name.m4a"), imageFileName = null, lyricFileName = null,
        tjKaraokeNumber = null, editedAudioFileName = null, editedAudioDurationSeconds = null, createdTimeMillis = id.toLong(),
    )

    private suspend fun trackNames(type: PlaylistType): List<String> {
        val playlistId = db.playlistDao().getPlaylistIdByType(type.name) ?: return emptyList()
        val namesById = db.audioMediaDao().getAll().associate { it.id to it.name }
        return db.playlistTrackDao().getLinkedAudioMediaIdList(playlistId).map { namesById.getValue(it) }.sorted()
    }

    @Test
    fun v1_백업의_비밀_곡은_전체와_즐겨찾기가_아니라_비밀_전체로_들어온다() = runTest {
        facade.ensureSystemPlaylists()
        val v1 = MigrationSnapshot(
            audioMedias = listOf(audio(101, "secret"), audio(102, "open")),
            playlists = listOf(
                MigrationPlaylist(1, "전체", "", null, 0, PlaylistType.TOTAL, 0),
                MigrationPlaylist(2, "미분류", "", null, 0, PlaylistType.UNCATEGORIZED, 0),
                MigrationPlaylist(3, "즐겨찾기", "", null, 0, PlaylistType.FAVORITE, 0),
                MigrationPlaylist(15, "나만 듣는 곡", "", null, 1, PlaylistType.SECRET, 0),
            ),
            tracks = listOf(
                MigrationTrack(1, 101, 1),
                MigrationTrack(1, 102, 2),
                MigrationTrack(2, 102, 1),
                MigrationTrack(3, 101, 1),
                MigrationTrack(15, 101, 1),
            ),
            editProjects = emptyList(),
            steps = emptyList(),
        )

        facade.applyMigrationPlan(MigrationPlanner.plan(v1, facade.fetchMigrationSnapshot()))

        assertEquals(listOf("open"), trackNames(PlaylistType.TOTAL))
        assertEquals(listOf("secret"), trackNames(PlaylistType.SECRET_TOTAL))
        assertEquals(listOf("open"), trackNames(PlaylistType.UNCATEGORIZED))
        assertEquals(emptyList<String>(), trackNames(PlaylistType.FAVORITE))
    }
}
