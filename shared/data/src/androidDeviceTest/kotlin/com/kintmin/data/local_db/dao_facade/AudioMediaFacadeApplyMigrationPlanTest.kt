package com.kintmin.data.local_db.dao_facade

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.domain.device_transfer.model.MigrationAnsweredQuestion
import com.kintmin.domain.device_transfer.model.MigrationCustomPractice
import com.kintmin.domain.device_transfer.model.MigrationEarnedBadge
import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationPassedTraining
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationTrack
import com.kintmin.domain.device_transfer.rule.MigrationPlanner
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.playlist.model.PlaylistType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 실기기/에뮬레이터에서 실행한다(Room + BundledSQLiteDriver). */
@RunWith(AndroidJUnit4::class)
class AudioMediaFacadeApplyMigrationPlanTest {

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

    private suspend fun idOf(type: PlaylistType): Int = db.playlistDao().getPlaylistIdByType(type.name)!!

    private suspend fun trackIds(playlistId: Int): List<Int> =
        db.playlistTrackDao().getPlaylistTrackWithMediaListFlow(playlistId).first().map { it.audioMediaEntity.id }

    @Test
    fun 계획을_세운_뒤_반영하기_전에_바뀐_소속은_다시_세지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val song = facade.addNewAudioMedia(
            newAudioMedia = AudioMediaEntity(
                source = "https://example.com/song",
                name = "곡",
                artist = "",
                description = "",
                rawAudioDurationSeconds = 10,
                audioFileNameWithExt = "song.m4a",
            ),
            requestedPlaylistId = null,
            shouldInsertAtTopOnDownload = false,
        ).audioMediaId
        // 보내는 쪽에서는 같은 곡이 찜돼 있고 내 플레이리스트에 담겨 있다.
        val source = MigrationSnapshot(
            audioMedias = listOf(
                MigrationAudioMedia(
                    id = 1, source = "https://example.com/song", name = "곡", artist = "", description = "",
                    rawAudioDurationSeconds = 10, audioFile = MigrationAudioFile.App("song.m4a"), imageFileName = null,
                    lyricFileName = null, tjKaraokeNumber = null, editedAudioFileName = null,
                    editedAudioDurationSeconds = null, createdTimeMillis = 0,
                ),
            ),
            playlists = listOf(
                MigrationPlaylist(1, "전체", "", null, 0, PlaylistType.TOTAL, 0),
                MigrationPlaylist(2, "즐겨찾기", "", null, 0, PlaylistType.FAVORITE, 0),
                MigrationPlaylist(3, "내 목록", "", null, 1, PlaylistType.USER, 0),
            ),
            tracks = listOf(MigrationTrack(1, 1, 1), MigrationTrack(2, 1, 1), MigrationTrack(3, 1, 1)),
            editProjects = emptyList(),
            steps = emptyList(),
        )
        val plan = MigrationPlanner.plan(source, facade.fetchMigrationSnapshot())

        // 곡을 다시 받는 동안 사용자가 찜하고 내 플레이리스트에 담았다.
        facade.setFavorite(song, isFavorite = true)
        val userPlaylistId = facade.addPlaylist(title = "내 목록", type = PlaylistType.USER)
        facade.addTrack(playlistId = userPlaylistId, audioMediaIdList = listOf(song))

        facade.applyMigrationPlan(plan)

        assertEquals(listOf(song), trackIds(idOf(PlaylistType.FAVORITE)))
        assertEquals(1, db.playlistDao().getPlaylistById(idOf(PlaylistType.FAVORITE)).audioMediaCount)
        assertEquals(emptyList<Int>(), trackIds(idOf(PlaylistType.UNCATEGORIZED)))
        assertEquals(0, db.playlistDao().getPlaylistById(idOf(PlaylistType.UNCATEGORIZED)).audioMediaCount)
    }

    @Test
    fun 기기_파일을_가리키는_곡은_앱_파일이_아니라_그_파일을_가리키는_행이_된다() = runTest {
        facade.ensureSystemPlaylists()
        val deviceAudio = MigrationAudioFile.Device("content://media/external/audio/media/1", "abc")
        val source = MigrationSnapshot(
            audioMedias = listOf(
                MigrationAudioMedia(
                    id = 1, source = "fileShare://sha256/abc", name = "곡", artist = "", description = "",
                    rawAudioDurationSeconds = 10, audioFile = deviceAudio, imageFileName = null,
                    lyricFileName = null, tjKaraokeNumber = null, editedAudioFileName = null,
                    editedAudioDurationSeconds = null, createdTimeMillis = 0,
                ),
            ),
            playlists = emptyList(),
            tracks = emptyList(),
            editProjects = emptyList(),
            steps = emptyList(),
        )

        facade.applyMigrationPlan(MigrationPlanner.plan(source, facade.fetchMigrationSnapshot()))

        val row = db.audioMediaDao().findByDeviceAudioSha256("abc")!!
        assertEquals(deviceAudio.uri, row.deviceAudioUri)
        assertNull(row.audioFileNameWithExt)
    }

    @Test
    fun 답한_문제는_두_번_받아도_늘지_않고_시각이_같으면_이_기기의_것이_남는다() = runTest {
        facade.ensureSystemPlaylists()
        fun answered(answeredAt: Long, chosen: String) =
            MigrationAnsweredQuestion(answeredAt, 10, "ARCADE_MIX", "CHORD_TRIAD", "MAJOR,MINOR", "MAJOR", chosen, 1_500)
        suspend fun receive(vararg questions: MigrationAnsweredQuestion) {
            val source = facade.fetchMigrationSnapshot().copy(answeredQuestions = questions.toList())
            facade.applyMigrationPlan(MigrationPlanner.plan(source, facade.fetchMigrationSnapshot()))
        }

        receive(answered(20, chosen = "MINOR"))
        repeat(2) { receive(answered(20, chosen = "MAJOR"), answered(30, chosen = "MAJOR")) }

        assertEquals(
            listOf(answered(20, chosen = "MINOR"), answered(30, chosen = "MAJOR")),
            facade.fetchMigrationSnapshot().answeredQuestions.sortedBy { it.answeredAtMillis },
        )
    }

    @Test
    fun 기준을_넘긴_기록도_두_번_받아도_늘지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val passed = listOf(
            MigrationPassedTraining(20, "LESSON", "CHORD_TRIAD", ""),
            MigrationPassedTraining(30, "CONFUSED_PAIR", "CHORD_TRIAD", "MAJOR,MINOR"),
        )
        val source = facade.fetchMigrationSnapshot().copy(passedTrainings = passed)

        repeat(2) { facade.applyMigrationPlan(MigrationPlanner.plan(source, facade.fetchMigrationSnapshot())) }

        assertEquals(passed, facade.fetchMigrationSnapshot().passedTrainings.sortedBy { it.passedAtMillis })
    }

    @Test
    fun 만든_연습은_두_번_받아도_하나이고_이_기기에서_고친_것이_남는다() = runTest {
        facade.ensureSystemPlaylists()
        suspend fun receive(vararg practices: MigrationCustomPractice) {
            val source = facade.fetchMigrationSnapshot().copy(customPractices = practices.toList())
            facade.applyMigrationPlan(MigrationPlanner.plan(source, facade.fetchMigrationSnapshot()))
        }
        val here = MigrationCustomPractice(20, "고친 이름", "INTERVAL", "MAJOR_THIRD,OCTAVE", "ADVANCED", 1, 10)
        val next = MigrationCustomPractice(30, "연습 2", "MAJOR_DEGREE", "0,4", null, null, 20)

        receive(here)
        repeat(2) { receive(here.copy(name = "옛 이름"), next) }

        assertEquals(listOf(here, next), facade.fetchMigrationSnapshot().customPractices.sortedBy { it.createdAtMillis })
    }

    @Test
    fun 받은_뱃지는_두_번_받아도_하나이고_이_기기에서_받은_때가_남는다() = runTest {
        facade.ensureSystemPlaylists()
        suspend fun receive(vararg badges: MigrationEarnedBadge) {
            val source = facade.fetchMigrationSnapshot().copy(earnedBadges = badges.toList())
            facade.applyMigrationPlan(MigrationPlanner.plan(source, facade.fetchMigrationSnapshot()))
        }
        val here = MigrationEarnedBadge("ARCADE_DEPTH", 10, earnedAtMillis = 20)
        val next = MigrationEarnedBadge("ARCADE_DEPTH", 20, earnedAtMillis = 30)

        receive(here)
        repeat(2) { receive(here.copy(earnedAtMillis = 90), next) }

        assertEquals(listOf(here, next), facade.fetchMigrationSnapshot().earnedBadges.sortedBy { it.level })
    }

    private fun melodySnapshot() = MigrationSnapshot(
        audioMedias = listOf(
            MigrationAudioMedia(
                id = 77, source = "melody://a", name = "곡", artist = "", description = "",
                rawAudioDurationSeconds = 10, audioFile = MigrationAudioFile.App("a.m4a"), imageFileName = null,
                lyricFileName = null, tjKaraokeNumber = null, editedAudioFileName = null,
                editedAudioDurationSeconds = null, createdTimeMillis = 0,
            ),
        ),
        playlists = emptyList(),
        tracks = emptyList(),
        editProjects = emptyList(),
        steps = emptyList(),
        melodyProjects = listOf(
            MigrationMelodyProject(
                name = "새 멜로디",
                score = MelodyScore(layers = listOf(MelodyAudioLayer.initial(MelodyMaterial.AppAudio(77), 1_000))),
                createdTimeMillis = 1, changedTimeMillis = 3, savedTimeMillis = 2, audioMediaId = 77,
            ),
        ),
    )

    @Test
    fun 멜로디_프로젝트는_새로_받은_곡의_id_로_이어지고_두_번_받아도_늘지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val source = melodySnapshot()

        repeat(2) { facade.applyMigrationPlan(MigrationPlanner.plan(source, facade.fetchMigrationSnapshot())) }

        val received = facade.fetchMigrationSnapshot()
        val songId = received.audioMedias.single().id
        val project = received.melodyProjects.single()
        assertEquals(songId, project.audioMediaId)
        assertEquals(setOf(MelodyMaterial.AppAudio(songId)), project.score.materials)
    }

    @Test
    fun 곡을_못_받아_끊긴_프로젝트는_다시_받을_때_이어지고_그_사이_고친_것과_바꾼_시각은_남는다() = runTest {
        facade.ensureSystemPlaylists()
        val source = melodySnapshot()
        facade.applyMigrationPlan(MigrationPlanner.plan(source.copy(audioMedias = emptyList()), facade.fetchMigrationSnapshot()))
        val plan = MigrationPlanner.plan(source, facade.fetchMigrationSnapshot())
        val row = db.melodyProjectDao().getAll().single()
        db.melodyProjectDao().updateName(row.id, "고친 이름", now = 9)

        facade.applyMigrationPlan(plan)

        val received = facade.fetchMigrationSnapshot()
        val songId = received.audioMedias.single().id
        val project = received.melodyProjects.single()
        assertEquals(songId, project.audioMediaId)
        assertEquals(setOf(MelodyMaterial.AppAudio(songId)), project.score.materials)
        assertEquals("고친 이름", project.name)
        assertEquals(9L, project.changedTimeMillis)
    }
}
