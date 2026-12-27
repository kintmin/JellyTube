package com.kintmin.data.local_db

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.database.JellyTubeDatabase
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
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 이전·복원의 적용 단계가 들은 기록과 만든 시각을 어떻게 적는지. 실기기/에뮬레이터에서 실행한다. */
@RunWith(AndroidJUnit4::class)
class ListenEventMigrationApplyTest {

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
        tjKaraokeNumber = null, editedAudioFileName = null, editedAudioDurationSeconds = null, createdTimeMillis = 1_111,
    )

    private fun event(startedAt: Long, audioMediaId: Int?, playlistId: Int?, isSecret: Boolean = false) =
        MigrationListenEvent(startedAt, audioMediaId, playlistId, 45_000, ListenStartReason.AUTO_ADVANCE, isSecret)

    // 보내는 기기: 곡 open(101) 은 운동(14)에, secret(102) 는 비밀(16)에 있다.
    private val source = MigrationSnapshot(
        audioMedias = listOf(audio(101, "open"), audio(102, "secret")),
        playlists = listOf(
            MigrationPlaylist(11, "전체", "", null, 0, PlaylistType.TOTAL, 0),
            MigrationPlaylist(12, "미분류", "", null, 0, PlaylistType.UNCATEGORIZED, 0),
            MigrationPlaylist(13, "즐겨찾기", "", null, 0, PlaylistType.FAVORITE, 0),
            MigrationPlaylist(14, "운동", "", null, 1, PlaylistType.USER, 2_222),
            MigrationPlaylist(15, "비밀 전체", "", null, 0, PlaylistType.SECRET_TOTAL, 0),
            MigrationPlaylist(16, "나만", "", null, 2, PlaylistType.SECRET, 0),
        ),
        tracks = listOf(
            MigrationTrack(11, 101, 1, createdTimeMillis = 3_333),
            MigrationTrack(14, 101, 1, createdTimeMillis = 4_444),
            MigrationTrack(15, 102, 1), MigrationTrack(16, 102, 1),
        ),
        editProjects = emptyList(),
        steps = emptyList(),
        listenEvents = listOf(
            event(startedAt = 10, audioMediaId = 101, playlistId = 14),
            // 보낸 쪽에서 비밀 표시가 빠져 있어도 받는 쪽의 곡 기준으로 다시 가른다.
            event(startedAt = 20, audioMediaId = 102, playlistId = 16, isSecret = false),
            event(startedAt = 30, audioMediaId = null, playlistId = null, isSecret = true),
            event(startedAt = 40, audioMediaId = 999, playlistId = 998),
        ),
    )

    private suspend fun apply(keepsOriginalTime: Boolean = true, source: MigrationSnapshot = this.source) =
        facade.applyMigrationPlan(
            MigrationPlanner.plan(source, facade.fetchMigrationSnapshot(), keepsOriginalTime = keepsOriginalTime),
        )

    @Test
    fun 못_받았던_곡이_다시_받을_때_들어오면_먼저_들어온_기록이_그_곡에_이어진다() = runTest {
        facade.ensureSystemPlaylists()
        val withoutOpen = source.copy(
            audioMedias = source.audioMedias.filter { it.id != 101 },
            tracks = source.tracks.filter { it.audioMediaId != 101 },
        )

        apply(source = withoutOpen)
        assertNull(db.listenEventDao().getAll().single { it.startedAt == 10L }.audioMediaId)
        apply()

        val events = db.listenEventDao().getAll()
        assertEquals(4, events.size)
        val open = db.audioMediaDao().getAll().single { it.name == "open" }
        assertEquals(open.id, events.single { it.startedAt == 10L }.audioMediaId)
        // 보내는 쪽에서 이미 곡이 없던 기록은 그대로 비어 있다.
        assertNull(events.single { it.startedAt == 30L }.audioMediaId)
    }

    @Test
    fun 들은_기록은_받는_기기의_곡과_플레이리스트를_가리키고_비밀은_다시_갈린다() = runTest {
        facade.ensureSystemPlaylists()

        apply()

        val idByName = db.audioMediaDao().getAll().associate { it.name to it.id }
        val events = db.listenEventDao().getAll().associateBy { it.startedAt }
        val open = events.getValue(10)
        assertEquals(idByName.getValue("open"), open.audioMediaId)
        assertEquals("운동", db.playlistDao().getPlaylistById(open.playlistId!!).name)
        assertEquals(45_000L, open.listenedMs)
        assertEquals("AUTO_ADVANCE", open.startReason)
        assertFalse(open.isSecret)
        assertEquals(idByName.getValue("secret"), events.getValue(20).audioMediaId)
        assertTrue(events.getValue(20).isSecret)
        // 곡이 지워진 기록은 실려 온 비밀 여부를 그대로 둔다.
        assertNull(events.getValue(30).audioMediaId)
        assertTrue(events.getValue(30).isSecret)
        // 보내는 쪽에 없는 곡과 플레이리스트를 가리키던 칸은 비운다.
        assertNull(events.getValue(40).audioMediaId)
        assertNull(events.getValue(40).playlistId)
    }

    @Test
    fun 비밀에서_풀며_비운_플레이리스트_칸은_다시_받아도_채워지지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        apply()
        val event = db.listenEventDao().getAll().single { it.startedAt == 20L }
        db.listenEventDao().releaseFromSecret(listOf(event.audioMediaId!!))
        assertNull(db.listenEventDao().getAll().single { it.startedAt == 20L }.playlistId)

        db.listenEventDao().insertAllIgnoringExisting(listOf(event.copy(id = 0)))
        db.listenEventDao().fillMissingAudioMedia(20L, event.audioMediaId!!)

        assertNull(db.listenEventDao().getAll().single { it.startedAt == 20L }.playlistId)
    }

    @Test
    fun 같은_기록을_두_번_받아도_늘지_않는다() = runTest {
        facade.ensureSystemPlaylists()

        apply()
        apply()

        assertEquals(4, db.listenEventDao().getAll().size)
    }

    @Test
    fun 기기를_옮기거나_되돌릴_때는_만든_시각과_담은_시각이_그대로다() = runTest {
        facade.ensureSystemPlaylists()

        apply(keepsOriginalTime = true)

        val open = db.audioMediaDao().getAll().single { it.name == "open" }
        assertEquals(1_111L, open.rawCreatedTime)
        val workout = db.playlistDao().getAll().single { it.name == "운동" }
        assertEquals(2_222L, workout.rawCreatedTime)
        val tracks = facade.fetchMigrationSnapshot().tracks.filter { it.audioMediaId == open.id }
        assertEquals(4_444L, tracks.single { it.playlistId == workout.id }.createdTimeMillis)
    }

    @Test
    fun 골라_보낸_것을_받으면_만든_시각과_담은_시각이_받은_때다() = runTest {
        facade.ensureSystemPlaylists()
        val before = System.currentTimeMillis()

        apply(keepsOriginalTime = false)

        val open = db.audioMediaDao().getAll().single { it.name == "open" }
        assertTrue(open.rawCreatedTime >= before)
        val workout = db.playlistDao().getAll().single { it.name == "운동" }
        assertTrue(workout.rawCreatedTime >= before)
        val tracks = facade.fetchMigrationSnapshot().tracks.filter { it.audioMediaId == open.id }
        assertTrue(tracks.all { it.createdTimeMillis!! >= before })
    }
}
