package com.kintmin.data.engine.aac_encoder

import android.media.MediaMetadataRetriever
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

@RunWith(AndroidJUnit4::class)
class AacEncoderImplTest {

    private val file = File(ApplicationProvider.getApplicationContext<android.content.Context>().cacheDir, "encoded.m4a")

    @Test
    fun 넘긴_길이만큼의_음원을_만든다() = runTest {
        var frame = 0L

        AacEncoderImpl().encode(file.path, SAMPLE_RATE, frameCount = SAMPLE_RATE * 3L) { out, count ->
            for (i in 0 until count) {
                val sample = (sin(2 * PI * 440 * frame++ / SAMPLE_RATE) * 0.5).toFloat()
                out[i * 2] = sample
                out[i * 2 + 1] = sample
            }
        }.getOrThrow()

        val durationMs = MediaMetadataRetriever().use {
            it.setDataSource(file.path)
            it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
        }
        assertTrue("$durationMs", durationMs in 2_900L..3_150L)
    }

    @Test
    fun 실패하면_쓰던_파일을_남기지_않는다() = runTest {
        val result = AacEncoderImpl().encode(file.path, SAMPLE_RATE, SAMPLE_RATE.toLong()) { _, _ -> error("렌더 실패") }

        assertTrue(result.isFailure)
        assertFalse(file.exists())
    }

    private companion object {
        const val SAMPLE_RATE = 48_000
    }
}
