package com.kintmin.data.local_db.converter

import com.kintmin.domain.audio_edit.model.AudioEditClip
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MelodyScoreJsonTest {

    @Test
    fun `저장한 악보를 그대로 되읽는다`() {
        val score = MelodyScore(
            bpm = 97,
            beatsPerBar = 3,
            layers = MelodyInstrument.entries.map { instrument ->
                MelodyNoteLayer(instrument, listOf(MelodyNote(240, 480, 60, velocity = 90)), volume = 0.4f, isMuted = instrument.isDrums)
            },
        )

        assertEquals(score, MelodyScoreJson.decode(MelodyScoreJson.encode(score)))
    }

    @Test
    fun `건반 사이의 음을 들은 높이 그대로 되읽는다`() {
        val notes = listOf(MelodyNote(0, 480, 60, cents = 50), MelodyNote(480, 480, 82, cents = -31), MelodyNote(960, 480, 60))
        val score = MelodyScore(layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, notes)))

        assertEquals(score, MelodyScoreJson.decode(MelodyScoreJson.encode(score)))
    }

    @Test
    fun `음원 레이어의 자리와 배치를 그대로 되읽는다`() {
        val timeline = AudioEditTimeline(
            originDurationMs = 3_000,
            clips = listOf(AudioEditClip(0, 500, positionMs = 100), AudioEditClip(1_000, 2_000, positionMs = 600, isLinkedToPrevious = true)),
            endMs = 1_800,
            guaranteedEndMs = MelodyAudioLayer.GUARANTEED_END_MS,
        )
        val materials = listOf(
            MelodyMaterial.AppAudio(7),
            MelodyMaterial.DeviceAudio("content://media/external/audio/media/3", "녹음"),
            MelodyMaterial.CopiedAudio("a.mp3", "효과음"),
        )
        val score = MelodyScore(layers = materials.map { MelodyAudioLayer(it, timeline, volume = 0.3f, isMuted = true) })

        assertEquals(score, MelodyScoreJson.decode(MelodyScoreJson.encode(score)))
    }

    @Test
    fun `이미 저장된 형식을 읽는다`() {
        val stored = """{"version":1,"bpm":120,"layers":[{"instrument":"LEAD","notes":[[0,480,69,100]],"volume":1.0,"isMuted":false}]}"""

        assertEquals(
            MelodyScore(
                bpm = 120,
                beatsPerBar = 4,
                layers = listOf(MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(0, 480, 69, 100)))),
            ),
            MelodyScoreJson.decode(stored),
        )
    }

    @Test
    fun `모르는 악기가 있으면 나머지만 읽지 않고 실패한다`() {
        assertNull(MelodyScoreJson.decode("""{"version":1,"bpm":120,"layers":[{"instrument":"UNKNOWN","notes":[],"volume":1.0,"isMuted":false}]}"""))
    }
}
