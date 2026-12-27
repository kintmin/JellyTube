package com.kintmin.data.local_db.dao_facade

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.PlaylistThumbnailEditEntity
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationEditProject
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.device_transfer.rule.MigrationPlanner
import com.kintmin.domain.playlist.model.PlaylistType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 실기기/에뮬레이터에서 실행한다(Room + BundledSQLiteDriver). */
@RunWith(AndroidJUnit4::class)
class RecentAudioMediaQueryTest {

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

    private suspend fun addAudioMedia(name: String, createdTime: Long = 0, requestedPlaylistId: Int? = null): Int =
        facade.addNewAudioMedia(
            newAudioMedia = AudioMediaEntity(
                source = "https://example.com/$name",
                name = name,
                artist = "아티스트",
                description = "",
                rawAudioDurationSeconds = 10,
                audioFileNameWithExt = "$name.m4a",
                imageFileNameWithExt = "$name.webp",
                rawCreatedTime = createdTime,
            ),
            requestedPlaylistId = requestedPlaylistId,
            shouldInsertAtTopOnDownload = false,
        ).audioMediaId

    private suspend fun recentlyAddedNames(limit: Int = 5): List<String> =
        db.audioMediaDao().getRecentlyAddedListFlow(limit).first().map { it.name }

    @Test
    fun 최근_추가된_곡은_최신순으로_상한까지만_나온다() = runTest {
        (1..6).forEach { addAudioMedia("곡$it", createdTime = it * 1_000L) }

        assertEquals(listOf("곡6", "곡5", "곡4", "곡3", "곡2"), recentlyAddedNames())
    }

    @Test
    fun 비밀_곡은_최근_목록에_나오지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        addAudioMedia("보통", createdTime = 1_000)
        val secret = addAudioMedia("비밀곡", createdTime = 2_000)
        facade.addTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(secret))
        db.audioMediaDao().updateLyricsEditedTime(secret, 5_000)
        facade.saveAudioEditTimeline(secret, "{}")
        facade.saveThumbnailEditDocument(secret, "{}")

        assertEquals(listOf("보통"), recentlyAddedNames())
        assertEquals(emptyList<String>(), db.audioMediaDao().getRecentlyLyricsEditedListFlow(0, 5).first())
        assertEquals(emptyList<String>(), db.audioMediaDao().getRecentlyAudioEditedListFlow(0, 5).first())
        assertEquals(emptyList<String>(), db.audioMediaDao().getRecentlyThumbnailEditedListFlow(0, 5).first())
    }

    @Test
    fun 처음_담긴_곳은_전체를_빼고_고른다() = runTest {
        facade.ensureSystemPlaylists()
        val userPlaylistId = facade.addPlaylist(title = "내 목록", type = PlaylistType.USER)
        val id = addAudioMedia("곡", requestedPlaylistId = userPlaylistId)

        assertEquals(userPlaylistId, db.playlistTrackDao().getFirstLandedPlaylist(id)?.id)
    }

    @Test
    fun 가사를_지우면_고친_시각도_비운다() = runTest {
        val id = addAudioMedia("곡")
        db.audioMediaDao().updateAudioMedia(id = id, lyricFileNameWithExt = "곡.lrc")
        db.audioMediaDao().updateLyricsEditedTime(id, 5_000)
        assertEquals(1, db.audioMediaDao().getRecentlyLyricsEditedListFlow(0, 5).first().size)

        db.audioMediaDao().clearLyricFile(id)

        assertNull(db.audioMediaDao().getDataById(id).lyricsEditedTime)
    }

    @Test
    fun 편집본을_되돌리면_편집_시각도_비운다() = runTest {
        val id = addAudioMedia("곡")
        facade.applyEditedAudio(id, null, "edited.m4a", 5L, "{}")
        assertEquals(1, db.audioMediaDao().getRecentlyAudioEditedListFlow(0, 5).first().size)

        facade.clearEditedAudio(id)

        assertNull(db.audioMediaDao().getDataById(id).audioEditedTime)
    }

    @Test
    fun 임시_저장한_음원은_재생_파일을_바꾸지_않고_편집한_목록에_나온다() = runTest {
        val id = addAudioMedia("곡")

        facade.saveAudioEditTimeline(id, "{}")

        val saved = db.audioMediaDao().getRecentlyAudioEditedListFlow(0, 5).first().single()
        assertEquals(id, saved.id)
        assertNull(saved.editedAudioFileNameWithExt)
        assertEquals("{}", db.audioEditProjectDao().getByAudioMediaId(id)?.timelineJson)
    }

    @Test
    fun 임시_저장한_썸네일은_되돌리면_목록에서_빠지고_편집도_사라진다() = runTest {
        val id = addAudioMedia("곡")
        facade.saveThumbnailEditDocument(id, "{}")
        val saved = db.audioMediaDao().getRecentlyThumbnailEditedListFlow(0, 5).first().single()
        assertEquals(id, saved.id)
        assertNull(saved.customImageFileNameWithExt)

        facade.clearCustomImage(id)

        assertEquals(emptyList<String>(), db.audioMediaDao().getRecentlyThumbnailEditedListFlow(0, 5).first().map { it.name })
        assertNull(db.thumbnailEditProjectDao().getByAudioMediaId(id))
    }

    @Test
    fun 표지를_고른_적_없는_플레이리스트도_되돌리면_임시_저장이_사라진다() = runTest {
        val playlistId = facade.addPlaylist(title = "목록", type = PlaylistType.USER)
        db.thumbnailEditProjectDao().upsert(PlaylistThumbnailEditEntity(playlistId = playlistId, documentJson = "{}"))

        facade.resetPlaylistImage(playlistId)

        assertNull(db.thumbnailEditProjectDao().getByPlaylistId(playlistId))
    }

    @Test
    fun 옮겨_온_임시_저장은_편집본이_없어도_편집한_시각을_이어받는다() = runTest {
        facade.ensureSystemPlaylists()
        val snapshot = editedSnapshot().copy(editProjects = listOf(MigrationEditProject(audioMediaId = 101, timelineJson = "{}")))

        facade.applyMigrationPlan(MigrationPlanner.plan(snapshot, facade.fetchMigrationSnapshot()))

        assertEquals(5_000L, db.audioMediaDao().getAll().single { it.name == "빠짐" }.audioEditedTime)
    }

    @Test
    fun 처음_담긴_곳은_먼저_담긴_분류_아닌_곳보다_내_플레이리스트를_고른다() = runTest {
        facade.ensureSystemPlaylists()
        val favoriteId = db.playlistDao().getPlaylistIdByType(PlaylistType.FAVORITE.name)!!
        val karaokeId = db.playlistDao().getPlaylistIdByType(PlaylistType.KARAOKE.name)!!
        val userPlaylistId = facade.addPlaylist(title = "내 목록", type = PlaylistType.USER)
        val id = addAudioMedia("곡")
        facade.addTrack(playlistId = favoriteId, audioMediaIdList = listOf(id))
        facade.setKaraokeNumber(id, "12345")
        facade.addTrack(playlistId = userPlaylistId, audioMediaIdList = listOf(id))

        assertEquals(userPlaylistId, db.playlistTrackDao().getFirstLandedPlaylist(id)?.id)
        assertTrue(karaokeId in db.playlistTrackDao().getLinkedPlaylistIdList(id))
    }

    @Test
    fun 내_플레이리스트에_담지_않은_곡은_미분류를_고른다() = runTest {
        facade.ensureSystemPlaylists()
        val id = addAudioMedia("곡")
        facade.setKaraokeNumber(id, "12345")

        val uncategorizedId = db.playlistDao().getPlaylistIdByType(PlaylistType.UNCATEGORIZED.name)!!
        assertEquals(uncategorizedId, db.playlistTrackDao().getFirstLandedPlaylist(id)?.id)
    }

    private fun editedSnapshot(): MigrationSnapshot {
        fun audio(id: Int, name: String, lyricFileName: String?, editedAudioFileName: String?) = MigrationAudioMedia(
            id = id, source = "https://youtu.be/$name", name = name, artist = "", description = "",
            rawAudioDurationSeconds = 10, audioFile = MigrationAudioFile.App("$name.m4a"), imageFileName = null, lyricFileName = lyricFileName,
            tjKaraokeNumber = null, editedAudioFileName = editedAudioFileName, editedAudioDurationSeconds = null,
            createdTimeMillis = id.toLong(), lyricsEditedTimeMillis = 5_000, audioEditedTimeMillis = 5_000,
        )
        return MigrationSnapshot(
            audioMedias = listOf(
                audio(101, "빠짐", lyricFileName = null, editedAudioFileName = null),
                audio(102, "있음", lyricFileName = "있음.lrc", editedAudioFileName = "있음_edit.m4a"),
            ),
            playlists = listOf(MigrationPlaylist(1, "전체", "", null, 0, PlaylistType.TOTAL, 0)),
            tracks = listOf(MigrationTrack(1, 101, 1), MigrationTrack(1, 102, 2)),
            editProjects = emptyList(),
            steps = emptyList(),
        )
    }

    @Test
    fun 옮겨_올_때_파일이_빠진_곡은_고친_시각도_비운다() = runTest {
        facade.ensureSystemPlaylists()

        facade.applyMigrationPlan(MigrationPlanner.plan(editedSnapshot(), facade.fetchMigrationSnapshot()))

        val byName = db.audioMediaDao().getAll().associateBy { it.name }
        assertNull(byName.getValue("빠짐").lyricsEditedTime)
        assertNull(byName.getValue("빠짐").audioEditedTime)
        assertEquals(5_000L, byName.getValue("있음").lyricsEditedTime)
        assertEquals(5_000L, byName.getValue("있음").audioEditedTime)
    }

    @Test
    fun 남이_골라_보낸_곡은_보낸_쪽에서_고친_시각을_가져오지_않는다() = runTest {
        facade.ensureSystemPlaylists()

        facade.applyMigrationPlan(
            MigrationPlanner.plan(editedSnapshot(), facade.fetchMigrationSnapshot(), keepsOriginalTime = false)
        )

        val received = db.audioMediaDao().getAll().single { it.name == "있음" }
        assertNull(received.lyricsEditedTime)
        assertNull(received.audioEditedTime)
    }
}
