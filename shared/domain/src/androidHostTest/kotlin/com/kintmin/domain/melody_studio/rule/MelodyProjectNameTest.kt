package com.kintmin.domain.melody_studio.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MelodyProjectNameTest {

    @Test
    fun `제목이 있으면 그대로 권하고, 이미 있으면 번호를 붙여 겹치지 않게 한다`() {
        val title = "비 오는 창가"
        val names = mutableListOf<String>()

        repeat(3) { names += MelodyProjectName.suggest(names, title) }

        assertEquals(title, names.first())
        assertEquals(names, names.distinct())
        assertFalse(names.any { title !in it })
    }

    @Test
    fun `제목이 없어도 이미 있는 이름은 권하지 않는다`() {
        val names = mutableListOf<String>()

        repeat(3) { names += MelodyProjectName.suggest(names) }

        assertEquals(names, names.distinct())
    }
}
