package com.kintmin.presentation.port

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.presentation.port.model.GuideToneMixer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideToneMixerTest {

    private val out = FloatArray(4_410)

    @Test
    fun `음표를 바꾸면 다음 렌더부터 바뀐 음표로 낸다`() {
        val mixer = GuideToneMixer()
        mixer.notes = listOf(PitchNote(0, 1_000, 60))
        mixer.render(0, out, out.size, 44_100)
        assertTrue(out.any { it != 0f })

        mixer.notes = emptyList()
        mixer.render(0, out, out.size, 44_100)

        assertTrue(out.all { it == 0f })
    }

    @Test
    fun `볼륨이 0 이면 무음이다`() {
        val mixer = GuideToneMixer()
        mixer.notes = listOf(PitchNote(0, 1_000, 60))
        mixer.volume = 0f

        mixer.render(0, out, out.size, 44_100)

        assertTrue(out.all { it == 0f })
    }

    @Test
    fun `미리듣기는 정한 길이만큼이고 넘치지 않는다`() {
        val samples = GuideToneMixer().previewSamples(midi = 69)

        assertEquals((GuideToneMixer.PREVIEW_SAMPLE_RATE * GuideToneMixer.PREVIEW_MS / 1000).toInt(), samples.size)
        assertTrue(samples.all { it in -1f..1f } && samples.any { it != 0f })
    }
}
