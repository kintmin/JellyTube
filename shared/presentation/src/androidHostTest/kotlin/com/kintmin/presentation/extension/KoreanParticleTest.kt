package com.kintmin.presentation.extension

import org.junit.Assert.assertEquals
import org.junit.Test

class KoreanParticleTest {

    @Test
    fun `조사는 앞말의 받침에 맞춘다`() {
        val names = listOf("장3도", "감7화음", "솔", "솔♯", "I IV V")

        assertEquals(listOf("장3도를", "감7화음을", "솔을", "솔♯을", "I IV V를"), names.map { it.withObjectParticle() })
        assertEquals(listOf("장3도와", "감7화음과", "솔과", "솔♯과", "I IV V와"), names.map { it.withAndParticle() })
        assertEquals(listOf("장3도로", "감7화음으로", "솔로", "솔♯으로", "I IV V로"), names.map { it.withDirectionParticle() })
    }
}
