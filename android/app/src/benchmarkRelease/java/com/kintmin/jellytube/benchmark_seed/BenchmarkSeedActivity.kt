package com.kintmin.jellytube.benchmark_seed

import android.os.Bundle
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.kintmin.domain.audio_media.model.DownloadedMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.jellytube.BuildConfig
import com.kintmin.presentation.deeplink.DeepLinkConstants
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get

/**
 * 매크로벤치마크가 부하 상태를 만드는 입구. `benchmarkRelease` 소스셋에만 있어 release APK 에는 없다.
 *
 * 끝났음을 **화면 텍스트로** 알리는 이유는, 다른 프로세스인 UI Automator 가 기다릴 수 있는 수단이
 * 그것뿐이기 때문이다. 결과 코드나 로그는 `am start` 로 띄운 쪽에 돌아가지 않는다.
 *
 * 그 텍스트에 **딥링크 주소를 그대로 실어** 보낸다. 부르는 쪽(`:android:benchmark`)은 주소 상수를
 * 의존하지 않으므로, id 만 주면 거기서 주소를 다시 조립해야 하고 그 사본이 어긋난다.
 */
class BenchmarkSeedActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val statusView = TextView(this)
        // 시드는 몇 분이 걸릴 수 있고, 그 사이 화면이 꺼지면 UI Automator 가 텍스트를 못 읽는다.
        statusView.keepScreenOn = true
        statusView.text = STATUS_RUNNING
        setContentView(statusView)

        val trackCount = intent.getIntExtra(BuildConfig.SEED_EXTRA_TRACK_COUNT, DEFAULT_TRACK_COUNT)
        lifecycleScope.launch {
            statusView.text = suspendRunCatching { seed(trackCount) }.fold(
                onSuccess = { playlistId ->
                    "${BuildConfig.SEED_STATUS_DONE} ${DeepLinkConstants.UrlBuilder.playlistContentScreen(playlistId)}"
                },
                onFailure = { "$STATUS_FAILED ${it.message}" },
            )
        }
    }

    /** 시드한 플레이리스트의 id 를 돌려준다. 부를 때마다 모자란 만큼만 채워, 다시 불러도 빠르다. */
    private suspend fun seed(trackCount: Int): Int {
        val playlistRepository = get<PlaylistRepository>()
        val audioMediaRepository = get<AudioMediaRepository>()

        playlistRepository.ensureSystemPlaylists().getOrThrow()

        val seeded = playlistRepository.getAllPlaylistFlow().first().find { it.name == PLAYLIST_NAME }
        val playlistId = seeded?.id
            ?: playlistRepository.addPlaylist(PLAYLIST_NAME, PlaylistType.USER).getOrThrow()

        for (index in (seeded?.audioMediaCount ?: 0) until trackCount) {
            audioMediaRepository.addAudioMedia(
                downloadedAudioMedia = seedMedia(index),
                playlistIdOnDownload = playlistId,
                shouldInsertAtTopOnDownload = false,
            ).getOrThrow()
        }
        return playlistId
    }

    /**
     * 행마다 제목 길이와 재생시간 자릿수가 달라야 글자 배치 비용이 실제처럼 섞인다. 모두 같은 값이면
     * 측정이 실제보다 가볍게 나온다.
     */
    private fun seedMedia(index: Int) = DownloadedMedia(
        downloadUrl = "https://benchmark.invalid/$index",
        title = "${BuildConfig.SEED_TRACK_TITLE_PREFIX} $index ${TITLE_PADDING.take(index % TITLE_PADDING.length)}",
        audioFileNameWithExt = "benchmark_$index.m4a",
        imageFileNameWithExt = null,
        duration = "${MIN_DURATION_SECONDS + index % DURATION_SPREAD_SECONDS}",
        uploader = "벤치마크 업로더 ${index % UPLOADER_COUNT}",
        description = "",
    )

    private companion object {
        const val DEFAULT_TRACK_COUNT = 2000
        const val PLAYLIST_NAME = "벤치마크"
        const val STATUS_RUNNING = "SEED_RUNNING"
        const val STATUS_FAILED = "SEED_FAILED"
        const val MIN_DURATION_SECONDS = 60
        const val DURATION_SPREAD_SECONDS = 300
        const val UPLOADER_COUNT = 20
        const val TITLE_PADDING = "가나다라마바사아자차카타파하"
    }
}
