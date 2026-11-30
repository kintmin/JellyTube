package com.kintmin.data.python_bridge

import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtractorVersionLogGateTest {

    @Test
    fun `첫 호출만 true 고 이후는 false 다`() {
        val gate = ExtractorVersionLogGate()

        assertTrue(gate.claim())
        assertFalse(gate.claim())
        assertFalse(gate.claim())
    }

    @Test
    fun `병렬로 불려도 정확히 하나만 true 를 받는다`() {
        val gate = ExtractorVersionLogGate()
        val start = CountDownLatch(1)
        val claimedCount = AtomicInteger(0)
        val threads = List(16) {
            Thread {
                start.await()
                if (gate.claim()) claimedCount.incrementAndGet()
            }.also { it.start() }
        }

        start.countDown()
        threads.forEach { it.join() }

        assertEquals(1, claimedCount.get())
    }
}
