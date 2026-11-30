package com.kintmin.jellytube.benchmark_seed

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Bundle
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.kintmin.domain.audio_media.model.DownloadedMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.jellytube.BuildConfig
import com.kintmin.presentation.deeplink.DeepLinkConstants
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import java.io.ByteArrayOutputStream
import kotlin.random.Random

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
                onSuccess = { it },
                onFailure = { "$STATUS_FAILED ${it.message}" },
            )
        }
    }

    /**
     * 완료 텍스트를 돌려준다. 재는 쪽이 쓸 주소를 **공백으로 이어** 싣는다 — 부르는 쪽은 주소
     * 상수를 의존하지 않아, id 만 주면 거기서 주소를 다시 조립해야 하고 그 사본이 어긋난다.
     *
     * 부를 때마다 모자란 만큼만 채워 다시 불러도 빠르다.
     */
    private suspend fun seed(trackCount: Int): String {
        val playlistRepository = get<PlaylistRepository>()
        val audioMediaRepository = get<AudioMediaRepository>()

        playlistRepository.ensureSystemPlaylists().getOrThrow()

        val playlists = playlistRepository.getAllPlaylistFlow().first()
        val seeded = playlists.find { it.name == PLAYLIST_NAME }
        val playlistId = seeded?.id
            ?: playlistRepository.addPlaylist(PLAYLIST_NAME, PlaylistType.USER).getOrThrow()

        // 담을 곡을 고르는 화면은 **이미 담긴 곡을 후보에서 뺀다.** 빈 플레이리스트라야 '전체' 의
        // 곡이 전부 후보로 떠 목록이 길어진다.
        val emptyPlaylistId = playlists.find { it.name == EMPTY_PLAYLIST_NAME }?.id
            ?: playlistRepository.addPlaylist(EMPTY_PLAYLIST_NAME, PlaylistType.USER).getOrThrow()

        val alreadySeeded = seeded?.audioMediaCount ?: 0
        if (alreadySeeded < trackCount) {
            // 압축은 한 번만 하고 나머지는 같은 파일을 복사한다. 곡마다 압축하면 시드에만 몇 분이
            // 걸리고, 복사해도 저장되는 것은 같은 webp 라 읽고 푸는 비용은 달라지지 않는다.
            // 파일 이름은 곡마다 달라야 이미지 캐시가 실제처럼 곡마다 따로 잡힌다.
            val fileManager = get<FileManager>()
            val sourceExt = fileManager
                .saveImageWithCompression(benchmarkImageBytes(), IMAGE_SOURCE_NAME).getOrThrow()
            for (index in alreadySeeded until trackCount) {
                val imageName = "$IMAGE_NAME_PREFIX$index"
                val ext = fileManager
                    .copyImageFile("$IMAGE_SOURCE_NAME.$sourceExt", imageName).getOrThrow()
                audioMediaRepository.addAudioMedia(
                    downloadedAudioMedia = seedMedia(index, "$imageName.$ext"),
                    playlistIdOnDownload = playlistId,
                    shouldInsertAtTopOnDownload = false,
                ).getOrThrow()
            }
        }
        return listOf(
            BuildConfig.SEED_STATUS_DONE,
            DeepLinkConstants.UrlBuilder.playlistContentScreen(playlistId),
            DeepLinkConstants.UrlBuilder.playlistAddScreen(emptyPlaylistId),
        ).joinToString(" ")
    }

    /**
     * 썸네일이 없으면 목록이 이미지를 풀지 않아 측정이 실제보다 가볍게 나온다.
     *
     * 유튜브 썸네일의 최대 크기로 만든다. 앱은 긴 변이 1024px 이상일 때만 반으로 줄이므로 이
     * 크기는 줄지 않고 그대로 저장되고, 푸는 비용은 픽셀 수를 따라간다. 단색 한 장으로는 그
     * 비용이 나오지 않아 그라디언트 위에 도형을 얹는다.
     */
    private fun benchmarkImageBytes(): ByteArray {
        val bitmap = Bitmap.createBitmap(IMAGE_WIDTH_PX, IMAGE_HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val random = Random(IMAGE_SEED)
        canvas.drawPaint(
            Paint().apply {
                shader = LinearGradient(
                    0f, 0f, IMAGE_WIDTH_PX.toFloat(), IMAGE_HEIGHT_PX.toFloat(),
                    random.nextInt(), random.nextInt(), Shader.TileMode.CLAMP,
                )
            }
        )
        repeat(IMAGE_SHAPE_COUNT) {
            canvas.drawCircle(
                random.nextFloat() * IMAGE_WIDTH_PX,
                random.nextFloat() * IMAGE_HEIGHT_PX,
                random.nextFloat() * IMAGE_SHAPE_MAX_RADIUS_PX,
                Paint().apply { color = random.nextInt() },
            )
        }
        return ByteArrayOutputStream()
            .also { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY_IGNORED, it) }
            .toByteArray()
    }

    /**
     * 행마다 제목 길이와 재생시간 자릿수가 달라야 글자 배치 비용이 실제처럼 섞인다. 모두 같은 값이면
     * 측정이 실제보다 가볍게 나온다.
     */
    private fun seedMedia(index: Int, imageFileNameWithExt: String) = DownloadedMedia(
        downloadUrl = "https://benchmark.invalid/$index",
        title = "${BuildConfig.SEED_TRACK_TITLE_PREFIX} $index ${TITLE_PADDING.take(index % TITLE_PADDING.length)}",
        audioFileNameWithExt = "benchmark_$index.m4a",
        imageFileNameWithExt = imageFileNameWithExt,
        duration = "${MIN_DURATION_SECONDS + index % DURATION_SPREAD_SECONDS}",
        uploader = "벤치마크 업로더 ${index % UPLOADER_COUNT}",
        description = "",
    )

    private companion object {
        const val DEFAULT_TRACK_COUNT = 2000
        const val PLAYLIST_NAME = "벤치마크"
        const val EMPTY_PLAYLIST_NAME = "벤치마크 빈 목록"
        const val STATUS_RUNNING = "SEED_RUNNING"
        const val STATUS_FAILED = "SEED_FAILED"
        const val MIN_DURATION_SECONDS = 60
        const val DURATION_SPREAD_SECONDS = 300
        const val UPLOADER_COUNT = 20
        const val TITLE_PADDING = "가나다라마바사아자차카타파하"
        const val IMAGE_WIDTH_PX = 1280
        const val IMAGE_HEIGHT_PX = 720
        const val IMAGE_SHAPE_COUNT = 40
        const val IMAGE_SHAPE_MAX_RADIUS_PX = 200
        const val IMAGE_SEED = 20_261_130
        const val IMAGE_SOURCE_NAME = "benchmark_source"
        const val IMAGE_NAME_PREFIX = "benchmark_image_"
        /** PNG 는 무손실이라 품질 인자를 보지 않는다. 저장되는 압축은 앱이 webp 로 다시 한다. */
        const val PNG_QUALITY_IGNORED = 100
    }
}
