package com.kintmin.presentation.port.playback

import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.port.MelodyPcm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MelodyStreamTest {

    @Test
    fun `듣는 사이 음원이 닫혀도 나머지 레이어는 이어서 들린다`() {
        val closed = object : MelodyPcm {
            override val sampleRate = 48_000
            override val durationMs = 1_000L
            override fun read(startFrame: Long, out: FloatArray, frameCount: Int) = error("닫힌 음원")
        }
        val score = MelodyScore(
            layers = listOf(
                MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(0, 480, 69))),
                MelodyAudioLayer(MelodyMaterial.AppAudio(1), AudioEditTimeline.initial(1_000)),
            ),
        )
        val out = FloatArray(4_800 * 2)

        assertEquals(4_800, MelodyStream(score, startAtMs = 0, pcmOf = { closed }).render(out, 4_800))
        assertTrue(out.max() > 0.05f)
    }
}
