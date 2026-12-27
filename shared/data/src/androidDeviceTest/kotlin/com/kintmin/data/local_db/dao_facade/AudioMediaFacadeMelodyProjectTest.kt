package com.kintmin.data.local_db.dao_facade

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.KaraokePitchEntity
import com.kintmin.data.local_db.model.MelodyProjectEntity
import com.kintmin.data.local_db.model.isUnfinished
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

/** 멜로디 프로젝트가 만드는 중으로 나오는 조건과 완성곡과의 연결. 실기기/에뮬레이터에서 실행한다. */
@RunWith(AndroidJUnit4::class)
class AudioMediaFacadeMelodyProjectTest {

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

    private val dao get() = db.melodyProjectDao()

    private suspend fun addProject(): Int =
        dao.insert(MelodyProjectEntity(name = "새 멜로디 1", scoreJson = "a", createdTime = 10, changedTime = 10)).toInt()

    private suspend fun saveAsNew(projectId: Int, savedTime: Long = 20, playlistId: Int? = null, durationSeconds: Long = 10): Int =
        facade.addMelodyAudioMedia(
            projectId = projectId,
            savedTime = savedTime,
            newAudioMedia = AudioMediaEntity(
                source = "melody://$savedTime", name = "곡", artist = "", description = "",
                rawAudioDurationSeconds = durationSeconds, audioFileNameWithExt = "$savedTime.m4a",
            ),
            requestedPlaylistId = playlistId,
            shouldInsertAtTopOnDownload = false,
        ).audioMediaId

    private suspend fun addSecretPlaylist(): Int = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)

    private suspend fun visibleIds(): List<Int> = dao.getVisibleListFlow().first().map { it.id }

    private suspend fun unfinishedIds(): List<Int> = dao.getVisibleListFlow().first().filter { it.isUnfinished }.map { it.id }

    @Test
    fun 곡으로_저장하면_빠지고_저장한_뒤에_고치면_다시_나온다() = runTest {
        val projectId = addProject()
        assertEquals(listOf(projectId), unfinishedIds())

        saveAsNew(projectId, savedTime = 20)
        assertEquals(emptyList<Int>(), unfinishedIds())
        assertEquals(listOf(projectId), visibleIds())

        dao.updateScore(projectId, "b", now = 30)
        assertEquals(listOf(projectId), unfinishedIds())
    }

    @Test
    fun 저장을_시작한_뒤에_고친_것은_저장된_것으로_치지_않는다() = runTest {
        val projectId = addProject()
        dao.updateScore(projectId, "b", now = 25)

        saveAsNew(projectId, savedTime = 20)

        assertEquals(listOf(projectId), unfinishedIds())
    }

    @Test
    fun 같은_내용을_다시_써도_바꾼_시각은_그대로다() = runTest {
        val projectId = addProject()

        dao.updateScore(projectId, "a", now = 99)
        dao.updateName(projectId, "새 멜로디 1", now = 99)

        assertEquals(10L, dao.getById(projectId)!!.changedTime)
    }

    @Test
    fun 완성곡이_비밀_곡이면_고쳐도_나오지_않는다() = runTest {
        val projectId = addProject()
        val audioMediaId = saveAsNew(projectId)
        facade.addTrack(playlistId = addSecretPlaylist(), audioMediaIdList = listOf(audioMediaId))

        assertEquals(emptyList<Int>(), visibleIds())
        dao.updateScore(projectId, "b", now = 30)

        assertEquals(emptyList<Int>(), visibleIds())
    }

    @Test
    fun 비밀_곡의_프로젝트를_새_곡으로_저장해도_드러난_곡으로_옮겨_잇지_않는다() = runTest {
        val projectId = addProject()
        val secretId = saveAsNew(projectId, playlistId = addSecretPlaylist())

        saveAsNew(projectId, savedTime = 40)
        dao.updateScore(projectId, "b", now = 50)

        assertEquals(secretId, dao.getById(projectId)!!.audioMediaId)
        assertEquals(emptyList<Int>(), unfinishedIds())
    }

    @Test
    fun 곡을_지우면_프로젝트는_남아_다시_나온다() = runTest {
        val projectId = addProject()
        facade.deleteAudioMedia(saveAsNew(projectId))

        assertEquals(listOf(projectId), unfinishedIds())
    }

    @Test
    fun 비밀_곡을_지우면_프로젝트도_지운다() = runTest {
        val projectId = addProject()
        facade.deleteAudioMedia(saveAsNew(projectId, playlistId = addSecretPlaylist()))

        assertNull(dao.getById(projectId))
    }

    @Test
    fun 원래_곡을_바꾸면_옛_소리에서_나온_것을_비우고_재생시간_합계를_맞춘다() = runTest {
        val projectId = addProject()
        val audioMediaId = saveAsNew(projectId, durationSeconds = 10)
        facade.applyEditedAudio(audioMediaId, "20.m4a", "edited.m4a", editedAudioDurationSeconds = 3, timelineJson = "{}")
        db.karaokePitchDao().upsert(KaraokePitchEntity(audioMediaId, "{}"))
        dao.updateScore(projectId, "b", now = 30)

        val previous = facade.replaceMelodyAudio(projectId, savedTime = 40, audioMediaId, "new.m4a", audioDurationSeconds = 25)

        assertEquals("edited.m4a", previous.editedAudioFileNameWithExt)
        val replaced = db.audioMediaDao().getDataById(audioMediaId)
        assertEquals("new.m4a", replaced.audioFileNameWithExt)
        assertNull(replaced.editedAudioFileNameWithExt)
        assertNull(db.audioEditProjectDao().getByAudioMediaId(audioMediaId))
        assertNull(db.karaokePitchDao().getByAudioMediaId(audioMediaId))
        db.playlistTrackDao().getLinkedPlaylistIdList(audioMediaId).forEach {
            assertEquals(25L, db.playlistDao().getPlaylistById(it).rawPlayTimeDuration)
        }
        assertEquals(emptyList<Int>(), unfinishedIds())
    }

    @Test
    fun 원래_곡을_바꾸기_전의_소리로_만든_편집본은_잇지_않는다() = runTest {
        val projectId = addProject()
        val audioMediaId = saveAsNew(projectId)
        facade.replaceMelodyAudio(projectId, savedTime = 40, audioMediaId, "new.m4a", audioDurationSeconds = 25)

        val result = runCatching { facade.applyEditedAudio(audioMediaId, "20.m4a", "edited.m4a", 3, "{}") }

        assertEquals(true, result.isFailure)
        assertNull(db.audioMediaDao().getDataById(audioMediaId).editedAudioFileNameWithExt)
    }
}
