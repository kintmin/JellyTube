package com.kintmin.data.local_db.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MelodyProjectEntityTest {

    private fun project(changedTime: Long, savedTime: Long?, audioMediaId: Int?) =
        MelodyProjectEntity(name = "", scoreJson = "", createdTime = 1, changedTime = changedTime, savedTime = savedTime, audioMediaId = audioMediaId)

    @Test
    fun `곡으로 저장하면 만드는 중이 아니고, 더 고치거나 그 곡이 사라지면 다시 만드는 중이다`() {
        assertTrue(project(changedTime = 10, savedTime = null, audioMediaId = null).isUnfinished)
        assertFalse(project(changedTime = 10, savedTime = 20, audioMediaId = 1).isUnfinished)
        assertTrue(project(changedTime = 30, savedTime = 20, audioMediaId = 1).isUnfinished)
        assertTrue(project(changedTime = 10, savedTime = 20, audioMediaId = null).isUnfinished)
    }
}
