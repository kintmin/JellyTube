package com.kintmin.data.local_db.converter

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PitchNotesJsonTest {

    @Test
    fun `저장한 음표를 그대로 읽는다`() {
        val notes = listOf(PitchNote(1_000, 1_600, 64), PitchNote(1_700, 2_200, 67))

        assertEquals(notes, PitchNotesJson.decode(PitchNotesJson.encode(notes)))
    }

    @Test
    fun `다른 형식 번호로 쓴 결과는 읽지 않아 다시 분석하게 한다`() {
        assertNull(PitchNotesJson.decode("""{"version":${PitchNotesJson.VERSION + 1},"notes":[[0,100,60]]}"""))
    }

    @Test
    fun `깨진 결과는 읽지 않는다`() {
        assertNull(PitchNotesJson.decode("{"))
    }

    @Test
    fun `값이 모자란 음표가 있으면 읽지 않는다`() {
        assertNull(PitchNotesJson.decode("""{"version":${PitchNotesJson.VERSION},"notes":[[100,200]]}"""))
    }

    @Test
    fun `겹치거나 순서가 어긋난 음표는 읽지 않는다`() {
        assertNull(PitchNotesJson.decode("""{"version":${PitchNotesJson.VERSION},"notes":[[0,500,60],[400,900,62]]}"""))
        assertNull(PitchNotesJson.decode("""{"version":${PitchNotesJson.VERSION},"notes":[[1000,1500,60],[0,500,62]]}"""))
    }

    @Test
    fun `길이가 없거나 목소리 범위를 벗어난 음표는 읽지 않는다`() {
        assertNull(PitchNotesJson.decode("""{"version":${PitchNotesJson.VERSION},"notes":[[500,500,60]]}"""))
        assertNull(PitchNotesJson.decode("""{"version":${PitchNotesJson.VERSION},"notes":[[0,500,${PitchNote.HIGHEST_MIDI + 1}]]}"""))
    }
}
