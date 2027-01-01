package com.kintmin.data.local_db.dao_facade

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationListenEvent
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.device_transfer.rule.MigrationPlanner
import com.kintmin.domain.listen_history.model.ListenStartReason
import com.kintmin.domain.playlist.model.PlaylistType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 실기기/에뮬레이터에서 실행한다(Room + BundledSQLiteDriver). */
@RunWith(AndroidJUnit4::class)
class AudioMediaFacadeKaraokePlaylistTest {

    private lateinit var db: JellyTubeDatabase
    private lateinit var facade: AudioMediaFacade

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder<JellyTubeDatabase>(
            context = ApplicationProvider.getApplicationContext()
        )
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

    private fun entity(
        name: String,
        tjKaraokeNumber: String? = null,
        source: String = "https://example.com/$name",
    ) = AudioMediaEntity(
        source = source,
        name = name,
        artist = "아티스트",
        description = "",
        rawAudioDurationSeconds = 10,
        audioFileNameWithExt = "$name.m4a",
        imageFileNameWithExt = "$name.webp",
        tjKaraokeNumber = tjKaraokeNumber,
    )

    private suspend fun addAudioMedia(name: String): Int =
        facade.addNewAudioMedia(
            newAudioMedia = entity(name),
            requestedPlaylistId = null,
            shouldInsertAtTopOnDownload = false,
        ).audioMediaId

    private suspend fun karaokeId(): Int = db.playlistDao().getPlaylistIdByType(PlaylistType.KARAOKE.name)!!

    private suspend fun trackIds(playlistId: Int): List<Int> =
        db.playlistTrackDao().getPlaylistTrackWithMediaListFlow(playlistId)
            .first().map { it.audioMediaEntity.id }

    @Test
    fun 번호를_붙이면_담기고_떼면_빠진다() = runTest {
        facade.ensureSystemPlaylists()
        val song = addAudioMedia("song")

        facade.setKaraokeNumber(song, "12345")
        assertEquals(listOf(song), trackIds(karaokeId()))

        facade.setKaraokeNumber(song, tjKaraokeNumber = null)
        assertEquals(emptyList<Int>(), trackIds(karaokeId()))
        assertEquals(0, db.playlistDao().getPlaylistById(karaokeId()).audioMediaCount)
    }

    @Test
    fun 번호를_붙여도_미분류에_남는다() = runTest {
        facade.ensureSystemPlaylists()
        val song = addAudioMedia("song")

        facade.setKaraokeNumber(song, "12345")

        assertEquals(listOf(song), trackIds(db.playlistDao().getPlaylistIdByType(PlaylistType.UNCATEGORIZED.name)!!))
    }

    @Test
    fun 번호를_바꿔_붙여도_한_번만_담긴다() = runTest {
        facade.ensureSystemPlaylists()
        val song = addAudioMedia("song")

        facade.setKaraokeNumber(song, "12345")
        facade.setKaraokeNumber(song, "67890")

        assertEquals(listOf(song), trackIds(karaokeId()))
        assertEquals(1, db.playlistDao().getPlaylistById(karaokeId()).audioMediaCount)
    }

    @Test
    fun 비밀_곡은_번호가_있어도_담기지_않고_비밀에서_나오면_담긴다() = runTest {
        facade.ensureSystemPlaylists()
        val song = addAudioMedia("song")
        facade.setKaraokeNumber(song, "12345")
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)

        facade.addTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(song))
        assertEquals(emptyList<Int>(), trackIds(karaokeId()))

        facade.setKaraokeNumber(song, "67890")
        assertEquals(emptyList<Int>(), trackIds(karaokeId()))

        facade.deleteTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(song))
        assertEquals(listOf(song), trackIds(karaokeId()))
    }

    @Test
    fun 번호가_붙은_곡이_든_복제본도_담긴다() = runTest {
        facade.ensureSystemPlaylists()

        val copy = facade.addNewAudioMedia(
            newAudioMedia = entity("copy", tjKaraokeNumber = "12345"),
            requestedPlaylistId = null,
            shouldInsertAtTopOnDownload = false,
        ).audioMediaId

        assertEquals(listOf(copy), trackIds(karaokeId()))
    }

    @Test
    fun 처음_만들_때_이미_번호가_붙은_곡을_모아_담는다() = runTest {
        // 노래방 연동이 없던 버전에서 번호를 붙여 둔 곡이다.
        val numbered = db.audioMediaDao().insertAudioMedia(entity("numbered", tjKaraokeNumber = "12345")).toInt()
        db.audioMediaDao().insertAudioMedia(entity("plain"))

        facade.ensureSystemPlaylists()

        assertEquals(listOf(numbered), trackIds(karaokeId()))
        assertEquals(1, db.playlistDao().getPlaylistById(karaokeId()).audioMediaCount)
    }

    private fun migrationAudio(id: Int, tjKaraokeNumber: String?) = MigrationAudioMedia(
        id = id, source = "https://example.com/sent$id", name = "곡$id", artist = "", description = "",
        rawAudioDurationSeconds = 10, audioFile = MigrationAudioFile.App("$id.m4a"), imageFileName = null, lyricFileName = null,
        tjKaraokeNumber = tjKaraokeNumber, editedAudioFileName = null, editedAudioDurationSeconds = null,
        createdTimeMillis = id.toLong(),
    )

    @Test
    fun 옮겨_오면_보낸_쪽_순서와_들은_기록을_잇고_받는_쪽에_번호가_있는_곡만_담는다() = runTest {
        facade.ensureSystemPlaylists()
        // 받는 기기에 이미 있는 곡이다. 보내는 쪽에만 번호가 있다.
        facade.addNewAudioMedia(
            newAudioMedia = entity("existing", source = "https://example.com/sent203"),
            requestedPlaylistId = null,
            shouldInsertAtTopOnDownload = false,
        )
        val source = MigrationSnapshot(
            audioMedias = listOf(migrationAudio(201, "111"), migrationAudio(202, "222"), migrationAudio(203, "333")),
            playlists = listOf(
                MigrationPlaylist(1, "전체", "", null, 0, PlaylistType.TOTAL, 0),
                MigrationPlaylist(7, "노래방 연동", "", null, 0, PlaylistType.KARAOKE, 0),
            ),
            tracks = listOf(
                MigrationTrack(1, 201, 1), MigrationTrack(1, 202, 2), MigrationTrack(1, 203, 3),
                MigrationTrack(7, 202, 1), MigrationTrack(7, 203, 2), MigrationTrack(7, 201, 3),
            ),
            editProjects = emptyList(),
            steps = emptyList(),
            listenEvents = listOf(
                MigrationListenEvent(1_000, 202, 7, 5_000, ListenStartReason.USER_SELECTED, isSecret = false),
            ),
        )

        facade.applyMigrationPlan(MigrationPlanner.plan(source, facade.fetchMigrationSnapshot()))

        val idByName = db.audioMediaDao().getAll().associate { it.name to it.id }
        assertEquals(listOf(idByName.getValue("곡202"), idByName.getValue("곡201")), trackIds(karaokeId()))
        assertEquals(2, db.playlistDao().getPlaylistById(karaokeId()).audioMediaCount)
        assertEquals(karaokeId(), db.listenEventDao().getAll().single().playlistId)
    }
}
