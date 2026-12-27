package com.kintmin.buildSrc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AppEditionTest {

    @Test
    fun `속성이 없으면 개인용이다`() {
        assertEquals(AppEdition.PERSONAL, AppEdition.parse(null))
    }

    @Test
    fun `스토어 값은 스토어다`() {
        assertEquals(AppEdition.STORE, AppEdition.parse(AppEdition.STORE.propertyValue))
    }

    @Test
    fun `모르는 값은 개인용으로 삼키지 않고 실패한다`() {
        assertFailsWith<IllegalStateException> { AppEdition.parse("Store") }
    }
}
