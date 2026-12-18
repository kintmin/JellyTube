package com.kintmin.domain.youtube.usecase

import com.kintmin.domain.youtube.repository.YoutubeRepository
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.model.AudioMediaListBySecret
import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.audio_media.model.DownloadedAudioMediaResult
import com.kintmin.domain.audio_media.model.MediaDownloadException
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.usecase.DownloadAudioMediaUseCase
import com.kintmin.domain.audio_track.model.AddedAudioTrack
import com.kintmin.domain.audio_track.model.AudioTrack
import com.kintmin.domain.audio_track.model.AudioTrackAggregate
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.lyrics.usecase.DownloadLyricsForAudioMediaUseCase
import com.kintmin.domain.playlist.model.Playlist
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.playlist.rule.PlaylistTextLimit
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import com.kintmin.domain.youtube.model.PlaylistDownloadFailure
import com.kintmin.domain.youtube.model.YoutubePlaylist
import com.kintmin.domain.youtube.model.YoutubePlaylistEntry
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistDownloadUseCaseTest {

    private fun audio(id: Int, source: String) = mockk<AudioMedia> {
        every { this@mockk.id } returns id
        every { this@mockk.source } returns source
        every { name } returns "곡$id"
    }

    private fun userPlaylist(id: Int, name: String) = mockk<Playlist> {
        every { this@mockk.id } returns id
        every { this@mockk.name } returns name
        every { type } returns PlaylistType.USER
    }

    private fun entry(id: String, available: Boolean = true, duration: Long? = 100) = YoutubePlaylistEntry(
        videoId = id,
        title = "제목 $id",
        durationSeconds = duration,
        unavailableCause = if (available) null else DownloadFailureCause.PRIVATE,
    )

    private var owned = listOf<AudioMedia>()
    private var playlists = listOf<Playlist>()
    /** 대상 재생목록의 곡 순서. 담기와 옮기기를 실제처럼 반영한다. */
    private val tracks = mutableListOf<Int>()
    private var secretIds = listOf<Int>()
    private val secretModeEnabled = MutableStateFlow(false)
    private val secretModeRepository = mockk<SecretModeRepository> {
        every { isEnabledFlow } returns secretModeEnabled
    }

    private val youtubeRepository = mockk<YoutubeRepository>()
    private val audioMediaRepository = mockk<AudioMediaRepository> {
        coEvery { getAudioMediaListIncludingSecret() } answers { Result.success(owned) }
        every { getAudioMediaListBySecretFlow() } answers {
            val (secret, general) = owned.partition { it.id in secretIds }
            flowOf(AudioMediaListBySecret(general = general, secret = secret))
        }
    }
    private val playlistRepository = mockk<PlaylistRepository> {
        every { getGeneralPlaylistFlow() } answers { flowOf(playlists.filterNot { it.type.isSecret }) }
        every { getSecretPlaylistFlow() } answers { flowOf(playlists.filter { it.type.isSecret }) }
    }
    private val addNewPlaylist = mockk<AddNewPlaylistUseCase> {
        coEvery { this@mockk(any()) } returns Result.success(50)
    }
    private val audioTrackRepository = mockk<AudioTrackRepository> {
        every { getAudioTrackAggregateListFlow(any()) } answers {
            val playlistId = firstArg<Int>()
            flowOf(
                tracks.mapIndexed { index, id ->
                    mockk<AudioTrackAggregate> {
                        every { audioMedia } returns audio(id, "")
                        every { audioTrack } returns mockk<AudioTrack> {
                            every { audioMediaId } returns id
                            every { this@mockk.playlistId } returns playlistId
                            every { trackSequence } returns index + 1
                        }
                    }
                },
            )
        }
        coEvery { addCustomAudioTrack(any(), any()) } answers {
            tracks += secondArg<List<Int>>()
            Result.success(AddedAudioTrack(unlinkedAudioMediaCount = 0))
        }
        every { getSecretAudioMediaIdListFlow() } answers { flowOf(secretIds) }
        coEvery { releaseFromSecretAndAddTrack(any(), any()) } answers {
            tracks += secondArg<List<Int>>()
            Result.success(Unit)
        }
        coEvery { reorderTracks(any(), any()) } answers {
            tracks.clear()
            tracks += secondArg<List<Int>>()
            Result.success(Unit)
        }
    }
    private var nextId = 100
    private val downloadAudio = mockk<DownloadAudioMediaUseCase> {
        coEvery { this@mockk(any(), true) } answers {
            val result = mockk<DownloadedAudioMediaResult> { every { audioMedia } returns audio(nextId++, firstArg()) }
            Result.success(result)
        }
    }
    private val downloadLyrics = mockk<DownloadLyricsForAudioMediaUseCase> {
        coEvery { this@mockk(any(), any(), any()) } returns Result.success(Unit)
    }

    private fun downloadUseCase() = DownloadYoutubePlaylistUseCase(
        audioMediaRepository, audioTrackRepository, playlistRepository, secretModeRepository, addNewPlaylist, downloadAudio,
        downloadLyrics, downloadLog,
    )

    private val debugLogs = mutableListOf<DebugLog>()
    private val downloadLog = mockk<AppLog>(relaxed = true) {
        every { sendDebugLog(any()) } answers { debugLogs += firstArg<DebugLog>() }
    }

    private val previewLog = mockk<AppLog>(relaxed = true)

    private fun previewUseCase() = PreviewPlaylistDownloadUseCase(
        youtubeRepository, audioMediaRepository, playlistRepository, secretModeRepository, previewLog,
    )

    @Test
    fun `다른 주소로 이미 받은 곡은 다시 받지 않고 받은 곡과 함께 유튜브 순서대로 새 재생목록에 담는다`() = runTest {
        owned = listOf(audio(7, "https://youtu.be/b?si=x"))
        val playlist = YoutubePlaylist(" 드라이브 ", listOf(entry("a"), entry("b"), entry("c")))

        val summary = downloadUseCase()(playlist) {}.getOrThrow()

        coVerify(exactly = 0) { downloadAudio("https://www.youtube.com/watch?v=b", any()) }
        coVerify { addNewPlaylist("드라이브") }
        assertEquals(listOf(100, 7, 101), tracks)
        assertEquals(50, summary.playlistId)
        assertEquals(2, summary.downloadedCount)
        assertEquals(1, summary.alreadyOnDeviceCount)
    }

    @Test
    fun `같은 이름의 재생목록이 있으면 거기에 합치고 이미 담긴 곡은 다시 담지 않는다`() = runTest {
        owned = listOf(audio(7, "https://www.youtube.com/watch?v=a"))
        playlists = listOf(userPlaylist(9, "드라이브"))
        tracks += 7

        val summary = downloadUseCase()(YoutubePlaylist("드라이브", listOf(entry("a"), entry("b")))) {}.getOrThrow()

        coVerify(exactly = 0) { addNewPlaylist(any()) }
        assertEquals(listOf(7, 100), tracks)
        assertEquals(9, summary.playlistId)
    }

    @Test
    fun `비공개 곡과 받지 못한 곡은 원인과 함께 남기고 나머지는 담는다`() = runTest {
        coEvery { downloadAudio("https://www.youtube.com/watch?v=b", true) } returns
            Result.failure(MediaDownloadException(DownloadFailureCause.BOT_CHECK))

        val summary = downloadUseCase()(
            YoutubePlaylist("목록", listOf(entry("a"), entry("b"), entry("x", available = false))),
        ) {}.getOrThrow()

        assertEquals(
            listOf(
                PlaylistDownloadFailure("제목 x", DownloadFailureCause.PRIVATE, isRetryable = false),
                PlaylistDownloadFailure("제목 b", DownloadFailureCause.BOT_CHECK, isRetryable = true),
            ),
            summary.failures,
        )
        assertEquals(listOf(100), tracks)
    }

    @Test
    fun `멈춰도 그때까지 받은 곡은 재생목록에 담는다`() = runTest {
        coEvery { downloadAudio("https://www.youtube.com/watch?v=b", true) } coAnswers { awaitCancellation() }
        val job = launch { downloadUseCase()(YoutubePlaylist("목록", listOf(entry("a"), entry("b")))) {} }
        advanceUntilIdle()

        job.cancelAndJoin()

        coVerify { addNewPlaylist("목록") }
        assertEquals(listOf(100), tracks)
    }

    @Test
    fun `다시 받으면 빠졌던 곡을 유튜브 순서의 제자리에 끼운다`() = runTest {
        owned = listOf(audio(1, "https://www.youtube.com/watch?v=a"), audio(3, "https://www.youtube.com/watch?v=c"))
        playlists = listOf(userPlaylist(9, "목록"))
        tracks += listOf(1, 3)

        downloadUseCase()(YoutubePlaylist("목록", listOf(entry("a"), entry("b"), entry("c")))) {}.getOrThrow()

        assertEquals(listOf(1, 100, 3), tracks)
    }

    @Test
    fun `다시 해도 받을 수 없는 영상은 다시 시도하지 않고 원인을 남긴다`() = runTest {
        coEvery { downloadAudio("https://www.youtube.com/watch?v=b", true) } returns
            Result.failure(MediaDownloadException(DownloadFailureCause.AGE_RESTRICTED))

        val summary = downloadUseCase()(YoutubePlaylist("목록", listOf(entry("a"), entry("b")))) {}.getOrThrow()

        assertEquals(
            listOf(PlaylistDownloadFailure("제목 b", DownloadFailureCause.AGE_RESTRICTED, isRetryable = false)),
            summary.failures,
        )
        coVerify(exactly = 1) { downloadAudio("https://www.youtube.com/watch?v=b", true) }
    }

    @Test
    fun `목록에서 못 받는다고 나온 곡은 사유를 몰라도 재시도 대상이 아니다`() = runTest {
        val unknown = YoutubePlaylistEntry(
            videoId = "x",
            title = "제목 x",
            durationSeconds = 100,
            unavailableCause = DownloadFailureCause.UNKNOWN,
        )

        val summary = downloadUseCase()(YoutubePlaylist("목록", listOf(entry("a"), unknown))) {}.getOrThrow()

        assertEquals(
            listOf(PlaylistDownloadFailure("제목 x", DownloadFailureCause.UNKNOWN, isRetryable = false)),
            summary.failures,
        )
        coVerify(exactly = 0) { downloadAudio("https://www.youtube.com/watch?v=x", any()) }
    }

    @Test
    fun `받아 둔 곡은 유튜브에서 비공개가 돼도 재생목록에 담는다`() = runTest {
        owned = listOf(audio(7, "https://www.youtube.com/watch?v=a"))

        val summary = downloadUseCase()(YoutubePlaylist("목록", listOf(entry("a", available = false), entry("b")))) {}.getOrThrow()

        assertEquals(listOf(7, 100), tracks)
        assertEquals(1, summary.alreadyOnDeviceCount)
        assertTrue(summary.failures.isEmpty())
    }

    @Test
    fun `가사를 찾는 사이에 멈춰도 받은 곡은 재생목록에 담는다`() = runTest {
        coEvery { downloadLyrics(any(), any(), any()) } coAnswers { awaitCancellation() }
        val job = launch { downloadUseCase()(YoutubePlaylist("목록", listOf(entry("a")))) {} }
        advanceUntilIdle()

        job.cancelAndJoin()

        assertEquals(listOf(100), tracks)
    }

    @Test
    fun `담을 곡이 하나도 없으면 빈 재생목록을 만들지 않는다`() = runTest {
        val summary = downloadUseCase()(YoutubePlaylist("목록", listOf(entry("x", available = false)))) {}.getOrThrow()

        assertNull(summary.playlistId)
        coVerify(exactly = 0) { addNewPlaylist(any()) }
    }

    @Test
    fun `상한을 넘는 유튜브 제목은 잘린 이름으로 재생목록을 만든다`() = runTest {
        downloadUseCase()(YoutubePlaylist("가".repeat(150), listOf(entry("a")))) {}.getOrThrow()

        coVerify { addNewPlaylist("가".repeat(PlaylistTextLimit.MAX_TITLE_LENGTH)) }
    }

    @Test
    fun `상한까지 같은 이름이면 유튜브 원제가 달라도 그 재생목록에 합친다`() = runTest {
        playlists = listOf(userPlaylist(9, "가".repeat(PlaylistTextLimit.MAX_TITLE_LENGTH)))

        val summary = downloadUseCase()(YoutubePlaylist("가".repeat(150), listOf(entry("a")))) {}.getOrThrow()

        assertEquals(9, summary.playlistId)
        coVerify(exactly = 0) { addNewPlaylist(any()) }
    }

    @Test
    fun `미리보기는 같은 영상을 한 번만 센다`() = runTest {
        owned = listOf(audio(7, "https://youtu.be/a"))
        playlists = listOf(userPlaylist(9, "드라이브 "))
        coEvery { youtubeRepository.fetchYoutubePlaylist("https://www.youtube.com/playlist?list=PLx") } returns Result.success(
            YoutubePlaylist("드라이브", listOf(entry("a"), entry("b", duration = 200), entry("b"), entry("x", available = false), entry("c", duration = null))),
        )

        val preview = previewUseCase()("https://m.youtube.com/watch?v=a&list=PLx&index=2").getOrThrow()

        assertEquals(4, preview.totalCount)
        assertEquals(1, preview.alreadyOnDeviceCount)
        assertEquals(2, preview.downloadCount)
        assertEquals(1, preview.unavailableCount)
        assertTrue(preview.mergesIntoExistingPlaylist)
    }

    @Test
    fun `재생목록을 읽지 못하면 붙여 넣은 원문 대신 재생목록 주소와 원인을 오류 로그로 보낸다`() = runTest {
        val error = IllegalStateException("No playlist entries in page")
        coEvery { youtubeRepository.fetchYoutubePlaylist(any()) } returns Result.failure(error)

        val result = previewUseCase()("https://youtu.be/secretVideo?list=PLx&si=sharer")

        assertTrue(result.isFailure)
        verify {
            previewLog.sendErrorLog(
                match {
                    it.tag == LogTag.DOWNLOAD && it.throwable === error &&
                        it.extras["url"] == "https://www.youtube.com/playlist?list=PLx"
                },
            )
        }
    }

    @Test
    fun `재생목록 주소가 아니면 붙여 넣은 원문을 로그 어디에도 싣지 않는다`() = runTest {
        val logs = mutableListOf<ErrorLog>()
        every { previewLog.sendErrorLog(capture(logs)) } returns Unit

        val result = previewUseCase()("https://youtu.be/secretVideo?si=sharer")

        assertTrue(result.isFailure)
        val log = logs.single()
        assertTrue(log.extras.isEmpty())
        assertTrue("secretVideo" !in log.throwable?.message.orEmpty())
    }

    @Test
    fun `미리보기는 받아 둔 곡이 비공개가 돼도 이미 있는 곡으로 센다`() = runTest {
        owned = listOf(audio(7, "https://youtu.be/a"))
        coEvery { youtubeRepository.fetchYoutubePlaylist("https://www.youtube.com/playlist?list=PLx") } returns
            Result.success(YoutubePlaylist("목록", listOf(entry("a", available = false), entry("x", available = false))))

        val preview = previewUseCase()("https://m.youtube.com/playlist?list=PLx").getOrThrow()

        assertEquals(1, preview.alreadyOnDeviceCount)
        assertEquals(1, preview.unavailableCount)
    }

    @Test
    fun `비밀모드가 꺼져 있으면 옮기기를 골랐어도 이미 있는 비밀 곡은 드러난 재생목록에 담지 않는다`() = runTest {
        owned = listOf(audio(7, "https://www.youtube.com/watch?v=a"))
        secretIds = listOf(7)

        val summary = downloadUseCase()(YoutubePlaylist("목록", listOf(entry("a"), entry("b"))), moveSecretOnDevice = true) {}.getOrThrow()

        assertEquals(listOf(100), tracks)
        assertEquals(0, summary.alreadyOnDeviceCount)
        assertEquals(1, summary.secretKeptCount)
        coVerify(exactly = 0) { audioTrackRepository.releaseFromSecretAndAddTrack(any(), any()) }
    }

    @Test
    fun `비밀모드에서 옮기기를 고르면 비밀 곡만 비밀에서 빼며 담고 유튜브 순서대로 둔다`() = runTest {
        secretModeEnabled.value = true
        owned = listOf(audio(7, "https://www.youtube.com/watch?v=b"))
        secretIds = listOf(7)

        val summary = downloadUseCase()(YoutubePlaylist("목록", listOf(entry("a"), entry("b"))), moveSecretOnDevice = true) {}.getOrThrow()

        coVerify { audioTrackRepository.releaseFromSecretAndAddTrack(50, listOf(7)) }
        assertTrue(debugLogs.any { it.tag == LogTag.DOWNLOAD && "audioMediaIds=[7]" in it.message })
        assertEquals(listOf(100, 7), tracks)
        assertEquals(1, summary.alreadyOnDeviceCount)
        assertEquals(0, summary.secretKeptCount)
    }

    @Test
    fun `비밀모드에서 남기기를 고르면 비밀 곡은 비밀 플레이리스트에 둔다`() = runTest {
        secretModeEnabled.value = true
        owned = listOf(audio(7, "https://www.youtube.com/watch?v=a"))
        secretIds = listOf(7)

        val summary = downloadUseCase()(YoutubePlaylist("목록", listOf(entry("a"), entry("b"))), moveSecretOnDevice = false) {}.getOrThrow()

        assertEquals(listOf(100), tracks)
        assertEquals(1, summary.secretKeptCount)
        coVerify(exactly = 0) { audioTrackRepository.releaseFromSecretAndAddTrack(any(), any()) }
    }

    @Test
    fun `미리보기는 비밀 곡을 이미 있는 곡과 따로 세고 비밀모드가 꺼져 있으면 제목을 내놓지 않는다`() = runTest {
        owned = listOf(audio(7, "https://youtu.be/a"), audio(8, "https://youtu.be/b"))
        secretIds = listOf(7)
        coEvery { youtubeRepository.fetchYoutubePlaylist("https://www.youtube.com/playlist?list=PLx") } returns
            Result.success(YoutubePlaylist("목록", listOf(entry("a"), entry("b"), entry("c"))))

        val hidden = previewUseCase()("https://m.youtube.com/playlist?list=PLx").getOrThrow()
        secretModeEnabled.value = true
        val shown = previewUseCase()("https://m.youtube.com/playlist?list=PLx").getOrThrow()

        assertEquals(1, hidden.alreadyOnDeviceCount)
        assertEquals(1, hidden.secretOnDeviceCount)
        assertNull(hidden.secretOnDeviceTitles)
        assertEquals(listOf("곡7"), shown.secretOnDeviceTitles)
    }

    @Test
    fun `비밀 곡을 확인하지 못하면 드러난 재생목록에 아무것도 담지 않고 실패한다`() = runTest {
        owned = listOf(audio(7, "https://www.youtube.com/watch?v=a"))
        every { audioTrackRepository.getSecretAudioMediaIdListFlow() } returns flow { throw IllegalStateException("db") }

        val result = downloadUseCase()(YoutubePlaylist("목록", listOf(entry("a"), entry("b")))) {}

        assertTrue(result.isFailure)
        assertTrue(tracks.isEmpty())
    }
}
