package com.kintmin.data.local_db.dao_facade

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.domain.playlist.model.PlaylistType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 실기기/에뮬레이터에서 실행한다(Room + BundledSQLiteDriver). */
@RunWith(AndroidJUnit4::class)
class SecretPlaylistQueryTest {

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

    private suspend fun addAudioMedia(name: String, durationSeconds: Long = 10): Int =
        facade.addNewAudioMedia(
            newAudioMedia = AudioMediaEntity(
                source = "https://example.com/$name",
                name = name,
                artist = "아티스트",
                description = "",
                rawAudioDurationSeconds = durationSeconds,
                audioFileNameWithExt = "$name.m4a",
                imageFileNameWithExt = "$name.webp",
            ),
            requestedPlaylistId = null,
            shouldInsertAtTopOnDownload = false,
        ).audioMediaId

    private suspend fun totalId(): Int = db.playlistDao().getPlaylistIdByType(PlaylistType.TOTAL.name)!!

    private suspend fun secretTotalId(): Int = db.playlistDao().getPlaylistIdByType(PlaylistType.SECRET_TOTAL.name)!!

    private suspend fun favoriteId(): Int = db.playlistDao().getPlaylistIdByType(PlaylistType.FAVORITE.name)!!

    private suspend fun secretFavoriteId(): Int? = db.playlistDao().getPlaylistIdByType(PlaylistType.SECRET_FAVORITE.name)

    private suspend fun trackIds(playlistId: Int): List<Int> =
        db.playlistTrackDao().getPlaylistTrackWithMediaListFlow(playlistId)
            .first().map { it.audioMediaEntity.id }

    @Test
    fun 시스템_플레이리스트는_하나도_빠짐없이_만들어진다() = runTest {
        facade.ensureSystemPlaylists()

        // 하나라도 없으면 받는 쪽 계획이 id 를 못 찾아 이전·복원이 통째로 실패한다.
        PlaylistType.entries.filter { it.isSystem }.forEach {
            assertNotNull("${it.name} 플레이리스트가 없다", db.playlistDao().getPlaylistIdByType(it.name))
        }
    }

    @Test
    fun 일반_쿼리에는_비밀이_나오지_않고_비밀_쿼리에는_비밀만_나온다() = runTest {
        facade.ensureSystemPlaylists()
        val open = addAudioMedia("open")
        val secret = addAudioMedia("secret")
        facade.addPlaylist(title = "드림", type = PlaylistType.USER)
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        facade.addTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(secret))

        val bySecret = db.audioMediaDao().getAudioMediaWithSecretListFlow().first().associate { it.audioMedia.id to it.isSecret }
        assertEquals(mapOf(open to false, secret to true), bySecret)
        // 모든 종류가 하나씩 있다. 쿼리의 가름이 isSecret 과 어긋나면 여기서 갈린다.
        val generalTypes = db.playlistDao().getGeneralPlaylistListFlow().first().map { PlaylistType.valueOf(it.type) }
        val secretTypes = db.playlistDao().getSecretPlaylistListFlow().first().map { PlaylistType.valueOf(it.type) }
        assertEquals(PlaylistType.entries.filterNot { it.isSecret }.toSet(), generalTypes.toSet())
        assertEquals(PlaylistType.entries.filter { it.isSecret }.toSet(), secretTypes.toSet())
    }

    @Test
    fun 비밀에_담으면_전체에서_빠져_비밀_전체로_옮겨진다() = runTest {
        facade.ensureSystemPlaylists()
        val visible = addAudioMedia("visible", 100)
        val secret = addAudioMedia("secret", 40)
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        facade.addTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(secret))

        assertEquals(listOf(visible), trackIds(totalId()))
        assertEquals(listOf(secret), trackIds(secretTotalId()))
        assertEquals(listOf(secret), db.playlistTrackDao().getSecretAudioMediaIdListFlow().first())

        // 격리가 저장에서 지켜지므로 읽는 쪽이 보정하지 않아도 저장된 값이 이미 맞다.
        val total = db.playlistDao().getPlaylistById(totalId())
        assertEquals(1, total.audioMediaCount)
        assertEquals(100L, total.rawPlayTimeDuration)
        assertEquals(total, db.playlistDao().getPlaylistFlow(totalId()).first())

        val secretTotal = db.playlistDao().getPlaylistById(secretTotalId())
        assertEquals(1, secretTotal.audioMediaCount)
        assertEquals(40L, secretTotal.rawPlayTimeDuration)
    }

    @Test
    fun 비밀_플레이리스트로_받은_곡은_전체가_아니라_비밀_전체에_담긴다() = runTest {
        facade.ensureSystemPlaylists()
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)

        val secret = facade.addNewAudioMedia(
            newAudioMedia = AudioMediaEntity(
                source = "https://example.com/secret",
                name = "secret",
                artist = "아티스트",
                description = "",
                rawAudioDurationSeconds = 40,
                audioFileNameWithExt = "secret.m4a",
                imageFileNameWithExt = "secret.webp",
            ),
            requestedPlaylistId = secretPlaylistId,
            shouldInsertAtTopOnDownload = false,
        ).audioMediaId

        assertEquals(emptyList<Int>(), trackIds(totalId()))
        assertEquals(listOf(secret), trackIds(secretTotalId()))
        assertEquals(listOf(secret), trackIds(secretPlaylistId))
    }

    @Test
    fun 전체의_썸네일은_담긴_첫_곡의_것이고_비어_있으면_없다() = runTest {
        facade.ensureSystemPlaylists()
        val secret = addAudioMedia("secret")
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        facade.addTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(secret))

        // 비밀 곡이 옮겨 가 "전체" 가 비었으므로 커버도 남지 않는다.
        assertEquals(null, db.playlistDao().getPlaylistFlow(totalId()).first()!!.imageFileNameWithExt)
        assertEquals("secret.webp", db.playlistDao().getPlaylistFlow(secretTotalId()).first()!!.imageFileNameWithExt)

        addAudioMedia("visible")

        assertEquals("visible.webp", db.playlistDao().getPlaylistFlow(totalId()).first()!!.imageFileNameWithExt)
        assertEquals("secret.webp", db.playlistDao().getPlaylistFlow(secretPlaylistId).first()!!.imageFileNameWithExt)
    }

    @Test
    fun 전체의_썸네일도_첫_곡이_고른_것을_따라간다() = runTest {
        facade.ensureSystemPlaylists()
        val visible = addAudioMedia("visible")

        facade.applyCustomImage(visible, "고른것.webp")

        assertEquals("고른것.webp", db.playlistDao().getPlaylistFlow(totalId()).first()!!.imageFileNameWithExt)

        facade.clearCustomImage(visible)

        assertEquals("visible.webp", db.playlistDao().getPlaylistFlow(totalId()).first()!!.imageFileNameWithExt)
    }

    @Test
    fun 비밀에_담으면_드러난_플레이리스트_연결을_모두_끊는다() = runTest {
        facade.ensureSystemPlaylists()
        val song = addAudioMedia("song")
        val userPlaylistId = facade.addPlaylist(title = "드림", type = PlaylistType.USER)
        facade.addTrack(playlistId = userPlaylistId, audioMediaIdList = listOf(song))
        facade.setFavorite(song, isFavorite = true)

        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        val unlinkedCount = facade.addTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(song))

        assertEquals(1, unlinkedCount)
        assertEquals(emptyList<Int>(), trackIds(userPlaylistId))
        assertEquals(0, db.playlistDao().getPlaylistFlow(userPlaylistId).first()!!.audioMediaCount)
        assertEquals(emptyList<Int>(), trackIds(favoriteId()))
        assertEquals(0, db.playlistDao().getPlaylistFlow(favoriteId()).first()!!.audioMediaCount)
        assertEquals(emptyList<Int>(), trackIds(totalId()))
        assertEquals(listOf(song), trackIds(secretTotalId()))
        assertEquals(listOf(song), trackIds(secretPlaylistId))
    }

    @Test
    fun 일반_플레이리스트에_담는_것은_다른_연결을_끊지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val song = addAudioMedia("song")
        val first = facade.addPlaylist(title = "드림", type = PlaylistType.USER)
        val second = facade.addPlaylist(title = "운동", type = PlaylistType.USER)
        facade.addTrack(playlistId = first, audioMediaIdList = listOf(song))

        val unlinkedCount = facade.addTrack(playlistId = second, audioMediaIdList = listOf(song))

        assertEquals(0, unlinkedCount)
        assertEquals(listOf(song), trackIds(first))
        assertEquals(listOf(song), trackIds(second))
    }

    @Test
    fun 비밀_곡의_찜은_일반_즐겨찾기가_아니라_비밀_찜으로_간다() = runTest {
        facade.ensureSystemPlaylists()
        val open = addAudioMedia("open")
        val secret = addAudioMedia("secret")
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        facade.addTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(secret))

        facade.setFavorite(open, isFavorite = true)
        facade.setFavorite(secret, isFavorite = true)

        assertEquals(listOf(open), trackIds(favoriteId()))
        assertEquals(listOf(secret), trackIds(secretFavoriteId()!!))
    }

    @Test
    fun 비밀에서_빼면_비밀_찜에서도_빠진다() = runTest {
        facade.ensureSystemPlaylists()
        val stays = addAudioMedia("stays")
        val leaves = addAudioMedia("leaves")
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        facade.addTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(stays, leaves))
        facade.setFavorite(stays, isFavorite = true)
        facade.setFavorite(leaves, isFavorite = true)

        facade.deleteTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(leaves))

        assertEquals(listOf(stays), trackIds(secretFavoriteId()!!))
        assertEquals(1, db.playlistDao().getPlaylistFlow(secretFavoriteId()!!).first()!!.audioMediaCount)
        // 비밀에서 나온 곡은 일반 즐겨찾기로 옮겨 가지 않는다. 다시 찜하면 그때 들어간다.
        assertEquals(emptyList<Int>(), trackIds(favoriteId()))
        // 돌아오지 않으면 그 곡은 어디에도 보이지 않는다.
        assertEquals(listOf(leaves), trackIds(totalId()))
        assertEquals(listOf(stays), trackIds(secretTotalId()))
    }

    @Test
    fun 비밀_플레이리스트를_지우면_남은_곡의_비밀_찜도_정리된다() = runTest {
        facade.ensureSystemPlaylists()
        val song = addAudioMedia("song")
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        facade.addTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(song))
        facade.setFavorite(song, isFavorite = true)

        facade.deletePlaylist(secretPlaylistId)

        assertEquals(emptyList<Int>(), trackIds(secretFavoriteId()!!))
        assertEquals(listOf(song), trackIds(totalId()))
        assertEquals(emptyList<Int>(), trackIds(secretTotalId()))
    }

    @Test
    fun 비밀에서_빼고_담으면_모든_비밀_자리에서_빠지고_전체로_돌아와_그_플레이리스트에_담긴다() = runTest {
        facade.ensureSystemPlaylists()
        val song = addAudioMedia("song")
        val first = facade.addPlaylist(title = "비밀1", type = PlaylistType.SECRET)
        val second = facade.addPlaylist(title = "비밀2", type = PlaylistType.SECRET)
        val open = facade.addPlaylist(title = "드라이브", type = PlaylistType.USER)
        facade.addTrack(playlistId = first, audioMediaIdList = listOf(song))
        facade.addTrack(playlistId = second, audioMediaIdList = listOf(song))
        facade.setFavorite(song, isFavorite = true)

        facade.releaseFromSecretAndAddTrack(playlistId = open, audioMediaIdList = listOf(song))

        assertEquals(listOf(song), trackIds(open))
        assertEquals(emptyList<Int>(), trackIds(first))
        assertEquals(emptyList<Int>(), trackIds(second))
        assertEquals(emptyList<Int>(), trackIds(secretFavoriteId()!!))
        assertEquals(emptyList<Int>(), trackIds(secretTotalId()))
        assertEquals(listOf(song), trackIds(totalId()))
        val uncategorized = db.playlistDao().getPlaylistIdByType(PlaylistType.UNCATEGORIZED.name)!!
        assertEquals(emptyList<Int>(), trackIds(uncategorized))
    }

    @Test
    fun 비밀에서_빼고_미분류에_담으면_비밀_자리에서_빠지고_미분류와_전체에_한_번씩_담긴다() = runTest {
        facade.ensureSystemPlaylists()
        val other = addAudioMedia("other")
        val song = addAudioMedia("song")
        val secret = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        facade.addTrack(playlistId = secret, audioMediaIdList = listOf(song))
        val uncategorized = db.playlistDao().getPlaylistIdByType(PlaylistType.UNCATEGORIZED.name)!!

        facade.releaseFromSecretAndAddTrack(playlistId = uncategorized, audioMediaIdList = listOf(song), shouldInsertAtTop = true)

        assertEquals(emptyList<Int>(), trackIds(secret))
        assertEquals(emptyList<Int>(), trackIds(secretTotalId()))
        assertEquals(listOf(song, other), trackIds(uncategorized))
        assertEquals(2, db.playlistDao().getPlaylistById(uncategorized).audioMediaCount)
        assertTrue(song in trackIds(totalId()))
    }

    @Test
    fun 이미_담긴_곡을_다시_담아도_한_번만_세고_순서를_밀지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val other = addAudioMedia("other")
        val song = addAudioMedia("song")
        val open = facade.addPlaylist(title = "드림", type = PlaylistType.USER)
        facade.addTrack(playlistId = open, audioMediaIdList = listOf(other))
        facade.addTrack(playlistId = open, audioMediaIdList = listOf(song), shouldInsertAtTop = true)
        val once = db.playlistDao().getPlaylistById(open)

        facade.addTrack(playlistId = open, audioMediaIdList = listOf(song), shouldInsertAtTop = true)

        val twice = db.playlistDao().getPlaylistById(open)
        assertEquals(listOf(song, other), trackIds(open))
        assertEquals(once.audioMediaCount, twice.audioMediaCount)
        assertEquals(once.rawPlayTimeDuration, twice.rawPlayTimeDuration)
    }

    @Test
    fun 비밀에서_빼고_미분류에_담기를_거듭해도_미분류에는_한_번만_센다() = runTest {
        facade.ensureSystemPlaylists()
        val song = addAudioMedia("song")
        val secret = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)
        facade.addTrack(playlistId = secret, audioMediaIdList = listOf(song))
        val uncategorized = db.playlistDao().getPlaylistIdByType(PlaylistType.UNCATEGORIZED.name)!!

        facade.releaseFromSecretAndAddTrack(playlistId = uncategorized, audioMediaIdList = listOf(song))
        facade.releaseFromSecretAndAddTrack(playlistId = uncategorized, audioMediaIdList = listOf(song))

        assertEquals(listOf(song), trackIds(uncategorized))
        assertEquals(1, db.playlistDao().getPlaylistById(uncategorized).audioMediaCount)
    }

    @Test
    fun 비밀에서_빼고_담기는_비밀_플레이리스트로는_하지_않는다() = runTest {
        facade.ensureSystemPlaylists()
        val song = addAudioMedia("song")
        val secretPlaylistId = facade.addPlaylist(title = "비밀", type = PlaylistType.SECRET)

        val result = runCatching { facade.releaseFromSecretAndAddTrack(playlistId = secretPlaylistId, audioMediaIdList = listOf(song)) }

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertEquals(emptyList<Int>(), trackIds(secretPlaylistId))
    }
}
