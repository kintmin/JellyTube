package com.kintmin.data.local_db

import androidx.room.Room
import androidx.room.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.dao.ListenEventDao
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.domain.playlist.model.PlaylistType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 실기기/에뮬레이터에서 실행한다(Room + BundledSQLiteDriver). */
@RunWith(AndroidJUnit4::class)
class ListenEventDaoTest {

    private lateinit var db: JellyTubeDatabase
    private lateinit var facade: AudioMediaFacade
    private lateinit var dao: ListenEventDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder<JellyTubeDatabase>(context = ApplicationProvider.getApplicationContext())
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        dao = db.listenEventDao()
        facade = AudioMediaFacade(
            db = db,
            audioMediaDao = db.audioMediaDao(),
            playlistDao = db.playlistDao(),
            playlistTrackDao = db.playlistTrackDao(),
            audioEditProjectDao = db.audioEditProjectDao(),
            thumbnailEditProjectDao = db.thumbnailEditProjectDao(),
            stepDao = db.stepDao(),
            karaokePitchDao = db.karaokePitchDao(),
            listenEventDao = dao,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun addAudioMedia(name: String, playlistId: Int? = null): Int =
        facade.addNewAudioMedia(
            newAudioMedia = AudioMediaEntity(
                source = "https://example.com/$name",
                name = name,
                artist = "",
                description = "",
                rawAudioDurationSeconds = 100,
                audioFileNameWithExt = "$name.m4a",
                imageFileNameWithExt = null,
            ),
            requestedPlaylistId = playlistId,
            shouldInsertAtTopOnDownload = false,
        ).audioMediaId

    private suspend fun totalId(): Int = db.playlistDao().getPlaylistIdByType(PlaylistType.TOTAL.name)!!

    private suspend fun listen(audioMediaId: Int, startedAt: Long, playlistId: Int? = null, listenedMs: Long = 30_000) =
        dao.insertNew(audioMediaId, playlistId, startedAt, listenedMs, "USER_SELECTED")!!

    private suspend fun summary() = dao.getSummaryFlow(0, Long.MAX_VALUE).first()

    @Test
    fun 같은_시각의_기록은_덮어쓰지_않고_1ms_뒤에_적는다() = runTest {
        facade.ensureSystemPlaylists()
        val a = addAudioMedia("a")
        val b = addAudioMedia("b")

        val first = listen(a, startedAt = 1_000)
        val second = listen(b, startedAt = 1_000)

        assertEquals(1_000L, first.startedAt)
        assertEquals(1_001L, second.startedAt)
        assertEquals(listOf(a, b), dao.getAll().sortedBy { it.startedAt }.map { it.audioMediaId })
    }

    @Test
    fun 들은_시간은_내_행에만_적히고_줄어들지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val a = addAudioMedia("a")
        val mine = listen(a, startedAt = 1_000)
        val other = listen(a, startedAt = 2_000)

        dao.updateListened(mine.id, mine.startedAt, 90_000)
        dao.updateListened(mine.id, mine.startedAt, 60_000)
        // id 는 같아도 시각이 다르면 다른 기록이다.
        dao.updateListened(other.id, startedAt = 9_999, listenedMs = 500_000)

        val rows = dao.getAll().associateBy { it.id }
        assertEquals(90_000L, rows.getValue(mine.id).listenedMs)
        assertEquals(30_000L, rows.getValue(other.id).listenedMs)
    }

    @Test
    fun 그_사이에_지워진_곡은_적지_않고_사라진_플레이리스트는_비워_적는다() = runTest {
        facade.ensureSystemPlaylists()
        val a = addAudioMedia("a")

        assertNull(dao.insertNew(audioMediaId = 9_999, playlistId = null, startedAt = 1, listenedMs = 30_000, startReason = "REPEAT"))
        assertNull(dao.insertNew(a, playlistId = 9_999, startedAt = 2, listenedMs = 30_000, startReason = "REPEAT")!!.playlistId)
        assertEquals(1, dao.getAll().size)
    }

    @Test
    fun 곡을_지우면_기록은_남고_합계에도_남지만_곡_목록에서는_빠진다() = runTest {
        facade.ensureSystemPlaylists()
        val a = addAudioMedia("a")
        val b = addAudioMedia("b")
        listen(a, startedAt = 1_000, playlistId = totalId(), listenedMs = 40_000)
        listen(b, startedAt = 2_000, playlistId = totalId(), listenedMs = 50_000)

        facade.deleteAudioMedia(a)

        val deleted = dao.getAll().single { it.startedAt == 1_000L }
        assertNull(deleted.audioMediaId)
        assertEquals(totalId(), deleted.playlistId)
        val summary = summary()
        assertEquals(90_000L, summary.listenedMs)
        assertEquals(2, summary.playCount)
        assertEquals(1, summary.audioMediaCount)
        assertEquals(listOf(b), dao.getTopAudioMediaListFlow(0, Long.MAX_VALUE, 10).first().map { it.audioMedia.id })
        assertEquals(90_000L, dao.getTopPlaylistListFlow(0, Long.MAX_VALUE, 10).first().single().listenedMs)
    }

    @Test
    fun 플레이리스트를_지우면_곡의_횟수는_남고_플레이리스트_순위에서만_빠진다() = runTest {
        facade.ensureSystemPlaylists()
        val a = addAudioMedia("a")
        val mine = facade.addPlaylist(title = "운동", type = PlaylistType.USER)
        facade.addTrack(mine, listOf(a))
        listen(a, startedAt = 1_000, playlistId = mine)

        facade.deletePlaylist(mine)

        val row = dao.getAll().single()
        assertEquals(a, row.audioMediaId)
        assertNull(row.playlistId)
        assertEquals(1, dao.getTopAudioMediaListFlow(0, Long.MAX_VALUE, 10).first().single().playCount)
        assertTrue(dao.getTopPlaylistListFlow(0, Long.MAX_VALUE, 10).first().isEmpty())
    }

    @Test
    fun 비밀_곡의_기록은_일반_통계_어디에도_나오지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val open = addAudioMedia("open")
        val secretPlaylist = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        val secret = addAudioMedia("secret", playlistId = secretPlaylist)
        listen(open, startedAt = 1_000)
        val secretRow = listen(secret, startedAt = 2_000, playlistId = secretPlaylist)

        assertTrue(secretRow.isSecret)
        assertEquals(1, summary().playCount)
        assertEquals(listOf(open), dao.getTopAudioMediaListFlow(0, Long.MAX_VALUE, 10).first().map { it.audioMedia.id })
        assertEquals(listOf(open), dao.getStaleAudioMediaListFlow(Long.MAX_VALUE).first().map { it.audioMedia.id })
        assertTrue(dao.getUnheardAudioMediaListFlow().first().isEmpty())
        assertTrue(dao.getTopPlaylistListFlow(0, Long.MAX_VALUE, 10).first().isEmpty())
        assertEquals(listOf(1_000L), dao.getRecordListFlow(0, Long.MAX_VALUE).first().map { it.startedAt })
    }

    @Test
    fun 곡이_비밀로_들어가면_지난_기록도_함께_가려진다() = runTest {
        facade.ensureSystemPlaylists()
        val a = addAudioMedia("a")
        listen(a, startedAt = 1_000)
        val secretPlaylist = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)

        facade.addTrack(secretPlaylist, listOf(a))

        assertTrue(dao.getAll().single().isSecret)
        assertEquals(0, summary().playCount)
    }

    @Test
    fun 비밀에서_풀린_곡의_기록은_드러나되_비밀_플레이리스트는_가리키지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val secretPlaylist = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        val a = addAudioMedia("a", playlistId = secretPlaylist)
        listen(a, startedAt = 1_000, playlistId = secretPlaylist)
        val open = facade.addPlaylist(title = "운동", type = PlaylistType.USER)

        facade.releaseFromSecretAndAddTrack(open, listOf(a))

        val row = dao.getAll().single()
        assertFalse(row.isSecret)
        assertNull(row.playlistId)
        assertEquals(1, summary().playCount)
        assertTrue(dao.getTopPlaylistListFlow(0, Long.MAX_VALUE, 10).first().isEmpty())
    }

    @Test
    fun 구간은_시작을_포함하고_끝을_포함하지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val a = addAudioMedia("a")
        listen(a, startedAt = 999)
        listen(a, startedAt = 1_000)
        listen(a, startedAt = 1_999)
        listen(a, startedAt = 2_000)

        assertEquals(2, dao.getSummaryFlow(1_000, 2_000).first().playCount)
        assertEquals(2, dao.getTopAudioMediaListFlow(1_000, 2_000, 10).first().single().playCount)
        assertEquals(listOf(1_000L, 1_999L), dao.getRecordListFlow(1_000, 2_000).first().map { it.startedAt })
    }

    @Test
    fun 인기곡은_횟수가_많은_순이고_같으면_오래_들은_순이다() = runTest {
        facade.ensureSystemPlaylists()
        val a = addAudioMedia("a")
        val b = addAudioMedia("b")
        val c = addAudioMedia("c")
        listen(a, startedAt = 1, listenedMs = 500_000)
        listen(b, startedAt = 2, listenedMs = 30_000)
        listen(b, startedAt = 3, listenedMs = 30_000)
        listen(c, startedAt = 4, listenedMs = 40_000)
        listen(c, startedAt = 5, listenedMs = 40_000)

        assertEquals(listOf(c, b), dao.getTopAudioMediaListFlow(0, Long.MAX_VALUE, 2).first().map { it.audioMedia.id })
    }

    @Test
    fun 한동안_듣지_않은_곡은_마지막으로_들은_때로_가르고_들은_적_없는_곡은_따로_나온다() = runTest {
        facade.ensureSystemPlaylists()
        val old = addAudioMedia("old")
        val older = addAudioMedia("older")
        val recent = addAudioMedia("recent")
        val never = addAudioMedia("never")
        listen(older, startedAt = 100)
        listen(old, startedAt = 200)
        listen(recent, startedAt = 300)
        // 오래전에도 들었지만 최근에 다시 들은 곡은 빠진다.
        listen(recent, startedAt = 5_000)

        val stale = dao.getStaleAudioMediaListFlow(beforeMillis = 1_000).first()

        assertEquals(listOf(old, older), stale.map { it.audioMedia.id })
        assertEquals(200L, stale.first().lastStartedAt)
        assertEquals(listOf(never), dao.getUnheardAudioMediaListFlow().first().map { it.id })
    }

    @Test
    fun 통계_질의는_테이블을_통째로_훑지_않는다() = runTest {
        suspend fun plan(sql: String): String = db.useReaderConnection { connection ->
            connection.usePrepared("EXPLAIN QUERY PLAN $sql") { statement ->
                buildString { while (statement.step()) appendLine(statement.getText(3)) }
            }
        }

        val range = "isSecret = 0 AND startedAt >= 0 AND startedAt < 10"
        listOf(
            "SELECT SUM(listenedMs) FROM LISTEN_EVENT WHERE $range",
            "SELECT audioMediaId, COUNT(*) FROM LISTEN_EVENT WHERE $range GROUP BY audioMediaId",
            "SELECT audioMediaId, MAX(startedAt) FROM LISTEN_EVENT WHERE isSecret = 0 GROUP BY audioMediaId",
            "SELECT 1 FROM AUDIO_MEDIA a WHERE NOT EXISTS (SELECT 1 FROM LISTEN_EVENT e WHERE e.audioMediaId = a.id)",
        ).forEach { sql ->
            val plan = plan(sql)
            assertFalse("$sql\n$plan", Regex("SCAN LISTEN_EVENT\\s*$", RegexOption.MULTILINE).containsMatchIn(plan))
            assertFalse("$sql\n$plan", Regex("SCAN e\\s*$", RegexOption.MULTILINE).containsMatchIn(plan))
        }
    }
}
