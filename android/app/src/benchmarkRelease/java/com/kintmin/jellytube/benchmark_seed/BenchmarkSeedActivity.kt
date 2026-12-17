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
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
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

        val playlists = playlistRepository.getGeneralPlaylistFlow().first()
        val seeded = playlists.find { it.name == PLAYLIST_NAME }
        val playlistId = seeded?.id
            ?: playlistRepository.addPlaylist(PLAYLIST_NAME, PlaylistType.USER).getOrThrow()

        // 담을 곡을 고르는 화면은 **이미 담긴 곡을 후보에서 뺀다.** 빈 플레이리스트라야 '전체' 의
        // 곡이 전부 후보로 떠 목록이 길어진다.
        val emptyPlaylistId = playlists.find { it.name == EMPTY_PLAYLIST_NAME }?.id
            ?: playlistRepository.addPlaylist(EMPTY_PLAYLIST_NAME, PlaylistType.USER).getOrThrow()

        // 곡이 이미 다 있어도 파일은 있어야 한다. 아래 블록 안에 두면 다시 부를 때 건너뛴다.
        writeSilentAudioOnce(get<FileManager>())

        val alreadySeeded = seeded?.audioMediaCount ?: 0
        if (alreadySeeded < trackCount) {
            // 곡마다 **색이 다른** 썸네일을 준다. 한 장을 복사하면 파일만 늘고 색이 같아, 이미지에서
            // 색을 뽑는 자리(플레이어 배경)가 실제보다 싸게 끝난다.
            //
            // 색이 팔레트에서 오므로 이미지 종류도 팔레트 수만큼이다. 그만큼만 압축하고 나머지는
            // 복사한다 — 파일 이름은 곡마다 달라 이미지 캐시는 실제처럼 곡마다 따로 잡힌다.
            val fileManager = get<FileManager>()
            val sourceFileNames = IMAGE_PALETTE.indices.map { variant ->
                val name = "$IMAGE_SOURCE_NAME$variant"
                val ext = fileManager
                    .saveImageWithCompression(benchmarkImageBytes(variant), name).getOrThrow()
                "$name.$ext"
            }
            for (index in alreadySeeded until trackCount) {
                val imageName = "$IMAGE_NAME_PREFIX$index"
                val ext = fileManager
                    .copyImageFile(sourceFileNames[index % sourceFileNames.size], imageName).getOrThrow()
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
            DeepLinkConstants.UrlBuilder.playerScreen(),
        ).joinToString(" ")
    }

    /**
     * 재생할 파일이 없으면 곡을 넘겨도 재생이 시작되지 않아, 미디어 서비스가 도는 동안의 경합이
     * 측정에서 빠진다. 무음 한 벌을 모든 곡이 함께 가리킨다 — 곡마다 두면 디스크만 수백 MB 든다.
     */
    private fun writeSilentAudioOnce(fileManager: FileManager) {
        val path = fileManager.getAudioFileFullPath(AUDIO_FILE_NAME).getOrThrow()
        val file = File(path)
        if (file.exists()) return
        file.parentFile?.mkdirs()
        file.writeBytes(silentWavBytes())
    }

    /** PCM 무음. 헤더 44바이트 뒤는 0 으로 두면 그대로 소리 없는 음원이 된다. */
    private fun silentWavBytes(): ByteArray {
        val byteRate = AUDIO_SAMPLE_RATE * AUDIO_CHANNELS * AUDIO_BITS_PER_SAMPLE / 8
        val dataSize = byteRate * AUDIO_SECONDS
        return ByteBuffer.allocate(WAV_HEADER_SIZE + dataSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(WAV_HEADER_SIZE - 8 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(AUDIO_CHANNELS.toShort())
            putInt(AUDIO_SAMPLE_RATE)
            putInt(byteRate)
            putShort((AUDIO_CHANNELS * AUDIO_BITS_PER_SAMPLE / 8).toShort())
            putShort(AUDIO_BITS_PER_SAMPLE.toShort())
            put("data".toByteArray())
            putInt(dataSize)
        }.array()
    }

    /**
     * 썸네일이 없으면 목록이 이미지를 풀지 않아 측정이 실제보다 가볍게 나온다.
     *
     * 유튜브 썸네일의 최대 크기로 만든다. 앱은 긴 변이 1024px 이상일 때만 반으로 줄이므로 이
     * 크기는 줄지 않고 그대로 저장되고, 푸는 비용은 픽셀 수를 따라간다. 단색 한 장으로는 그
     * 비용이 나오지 않아 그라디언트 위에 도형을 얹는다.
     *
     * **색은 무작위로 뽑지 않고 팔레트를 돌려쓴다.** 무작위면 이웃한 곡이 우연히 비슷해질 수
     * 있는데, 곡을 넘길 때마다 색이 확 바뀌어야 이미지에서 색을 뽑는 비용이 매번 실제로 든다.
     */
    private fun benchmarkImageBytes(index: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(IMAGE_WIDTH_PX, IMAGE_HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawPaint(
            Paint().apply {
                shader = LinearGradient(
                    0f, 0f, IMAGE_WIDTH_PX.toFloat(), IMAGE_HEIGHT_PX.toFloat(),
                    IMAGE_PALETTE[index % IMAGE_PALETTE.size],
                    // 색상환에서 반대쪽을 짝으로 잡아 한 장 안에서도 색이 멀리 벌어진다.
                    IMAGE_PALETTE[(index + IMAGE_PALETTE.size / 2) % IMAGE_PALETTE.size],
                    Shader.TileMode.CLAMP,
                )
            }
        )
        // 도형 자리는 흩어져 있기만 하면 되므로 곡마다 같은 배치를 쓴다. 바뀌어야 하는 것은 색이다.
        val random = Random(IMAGE_SEED)
        repeat(IMAGE_SHAPE_COUNT) { shapeIndex ->
            canvas.drawCircle(
                random.nextFloat() * IMAGE_WIDTH_PX,
                random.nextFloat() * IMAGE_HEIGHT_PX,
                random.nextFloat() * IMAGE_SHAPE_MAX_RADIUS_PX,
                Paint().apply { color = IMAGE_PALETTE[(index + shapeIndex) % IMAGE_PALETTE.size] },
            )
        }
        // 색을 뽑는 쪽은 색을 **군집으로 묶는다.** 큰 면이 몇 가지 색으로만 차 있으면 그 일이 너무
        // 쉽게 끝나, 실제 사진처럼 잘게 흩어진 색을 얹는다. 하위 비트만 흔들어 주조색은 그대로고
        // 눈에도 거의 보이지 않는다.
        val pixels = IntArray(IMAGE_WIDTH_PX * IMAGE_HEIGHT_PX)
        bitmap.getPixels(pixels, 0, IMAGE_WIDTH_PX, 0, 0, IMAGE_WIDTH_PX, IMAGE_HEIGHT_PX)
        for (i in pixels.indices) {
            pixels[i] = pixels[i] xor (random.nextInt() and NOISE_MASK)
        }
        bitmap.setPixels(pixels, 0, IMAGE_WIDTH_PX, 0, 0, IMAGE_WIDTH_PX, IMAGE_HEIGHT_PX)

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
        audioFileNameWithExt = AUDIO_FILE_NAME,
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

        /**
         * 노이즈가 흔드는 자리. 색을 뽑는 쪽이 RGB_565 로 줄여 읽으므로 채널마다 하위 5비트는
         * 흔들어야 그 단계에서도 색 가짓수가 남는다. 알파는 건드리지 않는다.
         */
        const val NOISE_MASK = 0x001F1F1F

        const val AUDIO_FILE_NAME = "benchmark_silence.wav"
        const val AUDIO_SAMPLE_RATE = 44_100
        const val AUDIO_CHANNELS = 2
        const val AUDIO_BITS_PER_SAMPLE = 16
        /** 곡을 빠르게 넘기며 재는 것이라 길 이유가 없다. */
        const val AUDIO_SECONDS = 5
        const val WAV_HEADER_SIZE = 44
        const val IMAGE_SOURCE_NAME = "benchmark_source_"
        const val IMAGE_NAME_PREFIX = "benchmark_image_"

        /**
         * 썸네일 색의 원본. 이웃한 곡이 **절대 비슷해지지 않게** 색상환을 고르게 돌며 잡았다.
         * 무작위로 뽑으면 우연히 가까운 색이 붙을 수 있고, 그러면 색을 다시 뽑는 비용이 빠진다.
         */
        val IMAGE_PALETTE = intArrayOf(
            0xFFE53935.toInt(), // 빨강
            0xFFFB8C00.toInt(), // 주황
            0xFFFDD835.toInt(), // 노랑
            0xFF43A047.toInt(), // 초록
            0xFF00ACC1.toInt(), // 청록
            0xFF1E88E5.toInt(), // 파랑
            0xFF5E35B1.toInt(), // 보라
            0xFFD81B60.toInt(), // 자홍
        )
        /** PNG 는 무손실이라 품질 인자를 보지 않는다. 저장되는 압축은 앱이 webp 로 다시 한다. */
        const val PNG_QUALITY_IGNORED = 100
    }
}
