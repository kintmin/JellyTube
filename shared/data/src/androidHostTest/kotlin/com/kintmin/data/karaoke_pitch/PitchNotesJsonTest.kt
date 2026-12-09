package com.kintmin.data.karaoke_pitch

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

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
}
