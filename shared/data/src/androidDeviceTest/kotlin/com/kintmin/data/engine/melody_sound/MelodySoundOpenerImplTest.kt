package com.kintmin.data.engine.melody_sound

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.engine.aac_encoder.AacEncoderImpl
import com.kintmin.domain.melody_studio.model.MelodySound
import com.kintmin.domain.melody_studio.port.MelodyPcm
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@RunWith(AndroidJUnit4::class)
class MelodySoundOpenerImplTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val opener = MelodySoundOpenerImpl(context)
    private val dir = File(context.cacheDir, "melody_sound_test")

    @Before
    fun setUp() {
        dir.mkdirs()
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    private suspend fun <T> opened(file: File, block: suspend (MelodyPcm) -> T): T {
        val job = Job()
        try {
            val sound = opener.open(file.path).stateIn(CoroutineScope(Dispatchers.IO + job)).first { it is MelodySound.Playable && it.isComplete }
            return block((sound as MelodySound.Playable).pcm)
        } finally {
            job.cancelAndJoin()
        }
    }

    private fun MelodyPcm.left(startFrame: Long, frameCount: Int): List<Float> {
        val out = FloatArray(frameCount * 2) { 9f }
        read(startFrame, out, frameCount)
        return List(frameCount) { out[it * 2] }
    }

    /** 프레임 번호가 곧 표본 값인 모노 16비트 WAV. */
    private fun rampWav(): File = File(dir, "ramp.wav").apply {
        val data = ByteBuffer.allocate(44 + RAMP_FRAMES * 2).order(ByteOrder.LITTLE_ENDIAN)
        data.put("RIFF".toByteArray()).putInt(36 + RAMP_FRAMES * 2).put("WAVEfmt ".toByteArray())
        data.putInt(16).putShort(1).putShort(1).putInt(22_050).putInt(44_100).putShort(2).putShort(16)
        data.put("data".toByteArray()).putInt(RAMP_FRAMES * 2)
        for (i in 0 until RAMP_FRAMES) data.putShort(i.toShort())
        writeBytes(data.array())
    }

    private suspend fun toneM4a(name: String): File = File(dir, name).apply {
        var frame = 0
        AacEncoderImpl().encode(path, 44_100, 44_100L * 3) { out, count ->
            for (i in 0 until count) {
                val sample = if (frame < 44_100) 0f else (0.5 * sin(2 * PI * 440 * frame / 44_100)).toFloat()
                out[i * 2] = sample
                out[i * 2 + 1] = sample
                frame++
            }
        }.getOrThrow()
    }

    @Test
    fun 모노_음원을_원하는_자리부터_읽고_없는_자리는_무음이다(): Unit = runBlocking {
        opened(rampWav()) { pcm ->
            assertEquals(22_050, pcm.sampleRate)
            assertEquals(1_000L, pcm.durationMs)
            assertEquals(List(5) { (10_000 + it) / 32768f }, pcm.left(10_000, 5))
            assertEquals(listOf(0f, 0f, 0f, 1 / 32768f), pcm.left(-2, 4))
            assertEquals(listOf((RAMP_FRAMES - 1) / 32768f, 0f, 0f), pcm.left(RAMP_FRAMES - 1L, 3))
        }
    }

    @Test
    fun 압축된_음원_여덟_개를_함께_열어도_소리가_제자리에_있다(): Unit = runBlocking {
        List(8) { index ->
            async(Dispatchers.Default) {
                opened(toneM4a("$index.m4a")) { pcm ->
                    assertTrue(pcm.left(0, 44_000).all { abs(it) < 0.01f })
                    assertTrue(pcm.left(44_100 + 4_410, 4_410).maxOf { abs(it) } > 0.4f)
                }
            }
        }.awaitAll()
    }

    @Test
    fun 임시_파일은_여는_동안에도_폴더에_남지_않고_닫으면_읽을_수_없다(): Unit = runBlocking {
        val pcm = opened(rampWav()) { pcm ->
            assertEquals(emptyList<String>(), context.cacheDir.list()!!.filter { it.endsWith(".pcm") })
            pcm
        }

        assertTrue(runCatching { pcm.left(0, 1) }.isFailure)
    }

    @Test
    fun 음원이_아니면_던진다(): Unit = runBlocking {
        val file = File(dir, "broken.mp3").apply { writeText("음원이 아니다") }

        assertTrue(runCatching { opener.open(file.path).first { it !is MelodySound.Preparing } }.isFailure)
        assertTrue(runCatching { opener.open(File(dir, "없음.mp3").path).first { it !is MelodySound.Preparing } }.isFailure)
    }

    private companion object {
        const val RAMP_FRAMES = 22_050
    }
}
