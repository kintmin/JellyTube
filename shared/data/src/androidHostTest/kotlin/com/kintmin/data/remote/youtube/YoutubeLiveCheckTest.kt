package com.kintmin.data.remote.youtube

import com.kintmin.data.remote.createHttpClient
import com.kintmin.data.remote.youtube.extract.YoutubePlayerDataSourceImpl
import com.kintmin.data.remote.youtube.extract.YoutubePlaylistDataSourceImpl
import com.kintmin.data.remote.youtube.transfer.InProcessAudioTransfer
import com.kintmin.data.remote.youtube.transfer.InProcessYoutubeAudioDownloader
import com.kintmin.data.remote.youtube.transfer.YoutubeDownloadError
import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.audio_media.model.downloadFailureCause
import com.kintmin.domain.common.suspendRunCatching
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toPath
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * 실제 유튜브에 앱의 추출기를 돌린다. 유튜브는 예고 없이 응답을 바꾸므로 사용자보다 먼저 알기 위해
 * 재생목록 확인은 매일 CI 가 이름으로 골라 부르고, 다운로드 확인은 손으로 돌린다. 네트워크와 유튜브 상태에 달려 있어 [ENABLE_ENV] 가 없으면 건너뛴다.
 *
 * CI 는 데이터센터 IP 라 유튜브가 봇 확인·429 로 막을 때가 있다. 사용자 기기와 무관하므로 실패가 아니라
 * 판정 불가로 건너뛰고, CI 는 그 건너뜀을 판정 불가로 알린다.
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
    fun `재생목록의 곡 정보를 읽는다`() = runBlocking {
        val entries = skipOnBotCheck { YoutubePlaylistDataSourceImpl(client).fetchPlaylist(DETAIL_PLAYLIST_ID).getOrThrow() }.entries

        // 구조가 바뀌면 곡 전부를 못 읽는다. 라이브처럼 원래 길이가 없는 곡 하나로는 실패하지 않게 전부를 보지 않는다.
        assertTrue("곡을 하나도 읽지 못했다", entries.isNotEmpty())
        assertTrue("제목이 없는 곡: ${entries.filter { it.title.isBlank() }.map { it.id }}", entries.all { it.title.isNotBlank() })
        assertTrue("길이를 읽은 곡이 없다", entries.any { it.durationSeconds != null })
    }

    @Test
    fun `재생목록을 다음 페이지까지 읽는다`() = runBlocking {
        val entries = skipOnBotCheck { YoutubePlaylistDataSourceImpl(client).fetchPlaylist(LARGE_PLAYLIST_ID).getOrThrow() }.entries

        // 한 페이지가 100곡이라, 넘으면 다음 페이지를 이어 읽은 것이다.
        assertTrue("곡 ${entries.size}개: 다음 페이지를 읽지 못했다", entries.size > YOUTUBE_PAGE_SIZE)
    }

    @Test
    fun `영상을 앱과 같은 경로로 끝까지 받는다`() = runBlocking {
        val downloader = InProcessYoutubeAudioDownloader(player, transfer, mockk(relaxed = true))

        val download = skipOnBotCheck {
            downloader.downloadYoutubeMedia(
                youtubeUrl = "https://www.youtube.com/watch?v=$VIDEO_ID",
                audioDownloadPath = File(downloadDir, VIDEO_ID).invariantSeparatorsPath,
                isSecret = false,
            ).getOrThrow()
        }

        assertTrue("받은 파일이 비었다", File(downloadDir, download.audioFileNameWithExt).length() > 0)
    }

    /** 앱은 HTTPS 가 거절될 때만 HLS 로 다시 추출하므로, 평소에는 지나지 않는 HLS 경로를 따로 본다. */
    @Test
    fun `HLS 를 고르면 그 경로로도 끝까지 받는다`() = runBlocking {
        val source = skipOnBotCheck { player.extractAudioSource(VIDEO_ID, preferHls = true).getOrThrow() }
        // HLS 가 없으면 추출기는 말없이 HTTPS 를 준다. 그래도 받아지므로 고른 것부터 본다.
        assertNotNull("HLS 를 고르지 못하고 ${source.clientName} 의 HTTPS(${source.formatId})로 넘어갔다", source.hlsSegmentUrls)
        val file = File(downloadDir, "hls.${source.fileExtension}")

        skipOnBotCheck { transfer.transfer(source, file.invariantSeparatorsPath.toPath()) }

        assertTrue("${source.clientName} ${source.formatId}: 받은 파일이 비었다", file.length() > 0)
    }

    /** 앱이 봇 확인으로 가리는 실패면 판정 불가로 건너뛴다. 가리는 규칙은 앱의 것을 그대로 쓴다. */
    private suspend fun <T> skipOnBotCheck(block: suspend () -> T): T {
        val result = suspendRunCatching { block() }
        result.exceptionOrNull()?.let { error ->
            assumeFalse(error.message, YoutubeDownloadError.classify(error).downloadFailureCause == DownloadFailureCause.BOT_CHECK)
        }
        return result.getOrThrow()
    }

    // 확인 대상은 yt-dlp 가 자기 테스트에 쓰는 것으로 고른다. 사라지면 yt-dlp 가 먼저 바꾸므로 따라 바꾼다.
    private companion object {
        const val ENABLE_ENV = "YOUTUBE_LIVE_CHECK"
        const val YOUTUBE_PAGE_SIZE = 100

        // "29C3: Not my department". 2015년 이후 바뀌지 않았고 youtube-dl 시절부터 쓰인다.
        const val DETAIL_PLAYLIST_ID = "PLwP_SiAcdui0KVebT0mU9Apz359a4ubsC"

        // "Uploads from Cauchemar". yt-dlp 의 "Large playlist" 로 1000곡이 넘는다.
        const val LARGE_PLAYLIST_ID = "UUBABnxM4Ar9ten8Mdjj1j0Q"

        // Blender 의 "Big Buck Bunny". yt-dlp 의 영상 추출기 첫 테스트이고, 자유 라이선스라 나라별 음원 권리로 막히지 않는다.
        const val VIDEO_ID = "YE7VzlLtp-4"
    }
}
