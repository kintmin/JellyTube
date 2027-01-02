package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.audio_edit.model.EditedAudioSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MelodyAudioSourceTest {

    private fun edited(origin: String) = EditedAudioSource.build(uniqueId = "edit", originSource = origin)

    @Test
    fun `만든 곡을 편집해 새 곡으로 저장해도 만든 곡으로 본다`() {
        val melody = MelodyAudioSource.build("1")

        assertTrue(MelodyAudioSource.isMelodyOrEdited(melody))
        assertTrue(MelodyAudioSource.isMelodyOrEdited(edited(melody)))
        assertTrue(MelodyAudioSource.isMelodyOrEdited(edited(edited(melody))))
    }

    @Test
    fun `받은 곡과 그 편집본은 만든 곡이 아니다`() {
        val downloaded = "https://youtube.com/watch?v=abc"

        assertFalse(MelodyAudioSource.isMelodyOrEdited(downloaded))
        assertFalse(MelodyAudioSource.isMelodyOrEdited(edited(downloaded)))
    }
}
