package com.kintmin.presentation.mvi

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntentThrottleTest {

    private var now = 1_000L
    private val throttle = IntentThrottle(windowMillis = 200, currentTimeMillis = { now })

    private data object Delete
    private data class Pick(val id: Int)

    @Test
    fun `같은 intent 가 창 안에 다시 오면 막는다`() {
        assertFalse(throttle.blocks(Delete))

        now += 100
        assertTrue(throttle.blocks(Delete))
    }

    @Test
    fun `창이 지나면 다시 통과시킨다`() {
        throttle.blocks(Delete)

        now += 200
        assertFalse(throttle.blocks(Delete))
    }

    @Test
    fun `누르고 있는 동안에도 창은 밀리지 않는다`() {
        throttle.blocks(Delete)

        // 50ms 간격으로 계속 눌러도 처음 통과로부터 창이 지나면 한 번 더 통과해야 한다.
        repeat(3) {
            now += 50
            assertTrue(throttle.blocks(Delete))
        }
        now += 50
        assertFalse(throttle.blocks(Delete))
    }

    @Test
    fun `값이 다른 intent 는 막지 않는다`() {
        assertFalse(throttle.blocks(Pick(1)))

        now += 10
        assertFalse(throttle.blocks(Pick(2)))
    }

    @Test
    fun `값이 같으면 다른 인스턴스라도 막는다`() {
        assertFalse(throttle.blocks(Pick(1)))

        now += 10
        assertTrue(throttle.blocks(Pick(1)))
    }

    @Test
    fun `다른 intent 를 거치면 직전 것을 다시 받는다`() {
        throttle.blocks(Pick(1))

        now += 10
        throttle.blocks(Pick(2))

        // 마지막으로 통과한 것만 기억한다 — 두 버튼을 번갈아 누르는 것은 연타가 아니다.
        now += 10
        assertFalse(throttle.blocks(Pick(1)))
    }
}
