package com.kintmin.data.local_db.dao_facade

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.MelodyProjectEntity
import com.kintmin.data.local_db.model.PlaylistTrackEntity
import com.kintmin.domain.audio_edit.model.EditedAudioSource
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.device_transfer.rule.MigrationPlanner
import com.kintmin.domain.melody_studio.rule.MelodyAudioSource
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
class AudioMediaFacadeMelodyPlaylistTest {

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

    private fun entity(name: String, source: String) = AudioMediaEntity(
        source = source,
        name = name,
        artist = "",
        description = "",
        rawAudioDurationSeconds = 10,
        audioFileNameWithExt = "$name.m4a",
    )

    private suspend fun saveMelody(name: String, shouldInsertAtTop: Boolean = false, requestedPlaylistId: Int? = null): Int {
        val projectId = db.melodyProjectDao()
            .insert(MelodyProjectEntity(name = name, scoreJson = "", createdTime = 10, changedTime = 10)).toInt()
        return facade.addMelodyAudioMedia(
            projectId = projectId,
            savedTime = 20,
            newAudioMedia = entity(name, MelodyAudioSource.build(name)),
            requestedPlaylistId = requestedPlaylistId,
            shouldInsertAtTopOnDownload = shouldInsertAtTop,
        ).audioMediaId
    }

    private suspend fun playlistId(type: PlaylistType): Int = db.playlistDao().getPlaylistIdByType(type.name)!!

    private suspend fun trackIds(type: PlaylistType): List<Int> =
        db.playlistTrackDao().getPlaylistTrackWithMediaListFlow(playlistId(type))
            .first().map { it.audioMediaEntity.id }

    private suspend fun countOf(type: PlaylistType): Int = db.playlistDao().getPlaylistById(playlistId(type)).audioMediaCount

    @Test
    fun 음악_만들기에서_저장한_곡만_담기고_지우면_빠진다() = runTest {
        facade.ensureSystemPlaylists()
        facade.addNewAudioMedia(entity("downloaded", "https://example.com/1"), null, false)
        val made = saveMelody("made")

        assertEquals(listOf(made), trackIds(PlaylistType.MELODY))
        assertEquals(1, countOf(PlaylistType.MELODY))

        facade.deleteAudioMedia(made)
        assertEquals(0, countOf(PlaylistType.MELODY))
    }

    @Test
    fun 새_곡을_맨_위에_넣는_설정을_따른다() = runTest {
        facade.ensureSystemPlaylists()
        val first = saveMelody("first")
        val second = saveMelody("second", shouldInsertAtTop = true)

        assertEquals(listOf(second, first), trackIds(PlaylistType.MELODY))
    }

    @Test
    fun 미분류에_담기지_않고_내_플레이리스트에서_빼도_돌아가지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val made = saveMelody("made")
        assertEquals(emptyList<Int>(), trackIds(PlaylistType.UNCATEGORIZED))
        assertEquals(0, countOf(PlaylistType.UNCATEGORIZED))
        assertEquals(playlistId(PlaylistType.MELODY), db.playlistTrackDao().getFirstLandedPlaylist(made)?.id)

        val userPlaylistId = facade.addPlaylist(title = "내 것", type = PlaylistType.USER)
        facade.addTrack(userPlaylistId, listOf(made))
        facade.deleteTrack(userPlaylistId, listOf(made))

        assertEquals(emptyList<Int>(), trackIds(PlaylistType.UNCATEGORIZED))
        assertEquals(listOf(made), trackIds(PlaylistType.MELODY))
    }

    @Test
    fun 받을_곳이_내_플레이리스트여도_프로젝트_곡에만_담긴다() = runTest {
        facade.ensureSystemPlaylists()
        val userPlaylistId = facade.addPlaylist(title = "내 것", type = PlaylistType.USER)

        val made = saveMelody("made", requestedPlaylistId = userPlaylistId)
        val edited = facade.addNewAudioMedia(
            newAudioMedia = entity("edited", EditedAudioSource.build("1", MelodyAudioSource.build("made"))),
            requestedPlaylistId = userPlaylistId,
            shouldInsertAtTopOnDownload = false,
        ).audioMediaId

        assertEquals(listOf(made, edited), trackIds(PlaylistType.MELODY))
        assertEquals(emptyList<Int>(), db.playlistTrackDao().getLinkedAudioMediaIdList(userPlaylistId))
    }

    @Test
    fun 받을_곳이_비밀이면_드러나지_않게_비밀에만_담긴다() = runTest {
        facade.ensureSystemPlaylists()
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)

        val made = saveMelody("made", requestedPlaylistId = secretPlaylistId)

        assertEquals(
            setOf(secretPlaylistId, playlistId(PlaylistType.SECRET_TOTAL)),
            db.playlistTrackDao().getLinkedPlaylistIdList(made).toSet(),
        )
    }

    @Test
    fun 비밀_곡이_되면_빠지고_비밀에서_나오면_돌아온다() = runTest {
        facade.ensureSystemPlaylists()
        val made = saveMelody("made")
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)

        facade.addTrack(secretPlaylistId, listOf(made))
        assertEquals(emptyList<Int>(), trackIds(PlaylistType.MELODY))
        assertEquals(0, countOf(PlaylistType.MELODY))

        facade.deleteTrack(secretPlaylistId, listOf(made))
        assertEquals(listOf(made), trackIds(PlaylistType.MELODY))
        assertEquals(1, countOf(PlaylistType.MELODY))
        assertEquals(0, countOf(PlaylistType.UNCATEGORIZED))

        facade.addTrack(secretPlaylistId, listOf(made))
        facade.releaseFromSecretAndAddTrack(playlistId(PlaylistType.UNCATEGORIZED), listOf(made))
        assertEquals(listOf(made), trackIds(PlaylistType.MELODY))
        assertEquals(0, countOf(PlaylistType.UNCATEGORIZED))
    }

    @Test
    fun 처음_만들_때_미분류에_있던_만든_곡을_옮겨_담되_비밀_곡은_뺀다() = runTest {
        // 프로젝트 곡이 없던 버전에서 저장한 곡이다.
        facade.ensureSystemPlaylists()
        val made = saveMelody("made")
        val secret = saveMelody("secret")
        facade.addTrack(facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET), listOf(secret))
        val downloaded = facade.addNewAudioMedia(entity("downloaded", "https://example.com/1"), null, false).audioMediaId
        val uncategorizedId = playlistId(PlaylistType.UNCATEGORIZED)
        db.playlistTrackDao().insertPlaylistTrackList(listOf(PlaylistTrackEntity(uncategorizedId, made, sequence = 2)))
        db.playlistDao().updatePlaylist(uncategorizedId, audioMediaCount = 2, rawPlayTimeDuration = 20)
        val oldId = playlistId(PlaylistType.MELODY)
        db.playlistTrackDao().deletePlaylistTrackByPlaylistId(oldId)
        db.playlistDao().deleteById(oldId)

        facade.ensureSystemPlaylists()

        assertEquals(listOf(made), trackIds(PlaylistType.MELODY))
        assertEquals(1, countOf(PlaylistType.MELODY))
        assertEquals(listOf(downloaded), trackIds(PlaylistType.UNCATEGORIZED))
        assertEquals(1, countOf(PlaylistType.UNCATEGORIZED))
    }

    @Test
    fun 프로젝트_곡이_없던_버전에서_옮겨_와도_미분류가_아니라_여기_담긴다() = runTest {
        facade.ensureSystemPlaylists()
        val source = MigrationSnapshot(
            audioMedias = listOf(
                MigrationAudioMedia(
                    id = 201, source = MelodyAudioSource.build("sent"), name = "곡", artist = "", description = "",
                    rawAudioDurationSeconds = 10, audioFile = MigrationAudioFile.App("201.m4a"), imageFileName = null,
                    lyricFileName = null, tjKaraokeNumber = null, editedAudioFileName = null,
                    editedAudioDurationSeconds = null, createdTimeMillis = 1,
                ),
            ),
            playlists = listOf(MigrationPlaylist(1, "전체", "", null, 0, PlaylistType.TOTAL, 0)),
            tracks = listOf(MigrationTrack(1, 201, 1)),
            editProjects = emptyList(),
            steps = emptyList(),
        )

        facade.applyMigrationPlan(MigrationPlanner.plan(source, facade.fetchMigrationSnapshot()))

        assertEquals(listOf(db.audioMediaDao().getAll().single().id), trackIds(PlaylistType.MELODY))
        assertEquals(1, countOf(PlaylistType.MELODY))
        assertEquals(0, countOf(PlaylistType.UNCATEGORIZED))
    }
}
