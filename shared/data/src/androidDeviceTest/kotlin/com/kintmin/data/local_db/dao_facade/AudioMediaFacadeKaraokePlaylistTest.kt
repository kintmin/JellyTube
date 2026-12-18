package com.kintmin.data.local_db.dao_facade

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.model.AudioMediaEntity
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
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun entity(name: String, tjKaraokeNumber: String? = null) = AudioMediaEntity(
        source = "https://example.com/$name",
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
}
