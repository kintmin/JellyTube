package com.kintmin.data.remote.youtube

import com.kintmin.data.remote.createHttpClient
import com.kintmin.data.remote.youtube.extract.YoutubePlayerDataSourceImpl
import com.kintmin.data.remote.youtube.extract.YoutubePlaylistDataSourceImpl
import com.kintmin.data.remote.youtube.transfer.InProcessAudioTransfer
import com.kintmin.data.remote.youtube.transfer.InProcessYoutubeAudioDownloader
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toPath
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * 실제 유튜브에 앱의 추출기를 돌린다. 유튜브는 예고 없이 응답을 바꾸므로 사용자보다 먼저 알기 위해
 * 매일 CI 가 부른다. 네트워크와 유튜브 상태에 달려 있어 [ENABLE_ENV] 가 없으면 건너뛴다.
 */
class YoutubeLiveCheckTest {

    private val client = createHttpClient()
    private val player = YoutubePlayerDataSourceImpl(client)
    private val transfer = InProcessAudioTransfer(client)
    private val downloadDir: File = Files.createTempDirectory("youtube-live-check").toFile()

    @Before
    fun enabledOnlyOnRequest() {
        assumeTrue("$ENABLE_ENV=1 일 때만 돈다", System.getenv(ENABLE_ENV) == "1")
    }

    @Test
    fun `재생목록을 다음 페이지까지 곡 정보와 함께 읽는다`() = runBlocking {
        val playlist = YoutubePlaylistDataSourceImpl(client).fetchPlaylist(PLAYLIST_ID).getOrThrow()

        // 한 페이지가 100곡이라, 넘으면 다음 페이지를 이어 읽은 것이다.
        assertTrue("곡 ${playlist.entries.size}개: 다음 페이지를 읽지 못했다", playlist.entries.size > YOUTUBE_PAGE_SIZE)
        val broken = playlist.entries.filter { it.unavailableReason == null && (it.title.isBlank() || it.durationSeconds == null) }
        assertTrue("제목이나 길이를 읽지 못한 곡: ${broken.map { it.id }}", broken.isEmpty())
    }

    @Test
    fun `뮤직비디오를 앱과 같은 경로로 끝까지 받는다`() = runBlocking { assertDownloads(MUSIC_VIDEO_ID) }

    @Test
    fun `자동 생성 음원을 앱과 같은 경로로 끝까지 받는다`() = runBlocking { assertDownloads(TOPIC_AUDIO_ID) }

    /** 앱은 HTTPS 가 거절될 때만 HLS 로 다시 추출하므로, 평소에는 지나지 않는 HLS 경로를 따로 본다. */
    @Test
    fun `HLS 를 고르면 그 경로로도 끝까지 받는다`() = runBlocking {
        val source = player.extractAudioSource(MUSIC_VIDEO_ID, preferHls = true).getOrThrow()
        val file = File(downloadDir, "hls.${source.fileExtension}")

        transfer.transfer(source, file.invariantSeparatorsPath.toPath())

        assertTrue("${source.clientName} ${source.formatId}: 받은 파일이 비었다", file.length() > 0)
    }

    private suspend fun assertDownloads(videoId: String) {
        val downloader = InProcessYoutubeAudioDownloader(player, transfer, mockk(relaxed = true))

        val download = downloader.downloadYoutubeMedia(
            youtubeUrl = "https://www.youtube.com/watch?v=$videoId",
            audioDownloadPath = File(downloadDir, videoId).invariantSeparatorsPath,
            isSecret = false,
        ).getOrThrow()

        assertTrue("$videoId: 받은 파일이 비었다", File(downloadDir, download.audioFileNameWithExt).length() > 0)
    }

    private companion object {
        const val ENABLE_ENV = "YOUTUBE_LIVE_CHECK"
        const val YOUTUBE_PAGE_SIZE = 100

        // 유튜브 공식 "Music" 채널이 운영하는 182곡짜리 재생목록이다.
        const val PLAYLIST_ID = "PLFgquLnL59alCl_2TQvOiD5Vgm1hCaGSI"

        // Rick Astley "Never Gonna Give You Up". yt-dlp 도 테스트에 쓰는, 사라질 일이 드문 영상이다.
        const val MUSIC_VIDEO_ID = "dQw4w9WgXcQ"
        const val TOPIC_AUDIO_ID = "-aIiQj79b6Q"
    }
}
