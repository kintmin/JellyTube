package com.kintmin.data.remote.client.youtube.transfer

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TransferRetryPlanTest {

    @Test
    fun `5xx 와 429 만 같은 주소로 다시 받는다`() {
        listOf(429, 500, 503, 599).forEach { assertTrue(TransferRetryPlan.isTransient(it), "$it") }
        listOf(200, 206, 400, 403, 404, 410, 600).forEach { assertFalse(TransferRetryPlan.isTransient(it), "$it") }
    }

    @Test
    fun `재시도는 한도까지 간격을 늘려 가며 한다`() {
        val delays = generateSequence(1) { it + 1 }.map(TransferRetryPlan::delaySeconds).takeWhile { it != null }.take(100).toList()

        assertTrue(delays.isNotEmpty())
        assertTrue(delays.size < 100)
        assertTrue(delays.zipWithNext().all { (a, b) -> a!! < b!! })
        assertNull(TransferRetryPlan.delaySeconds(0))
    }
}
