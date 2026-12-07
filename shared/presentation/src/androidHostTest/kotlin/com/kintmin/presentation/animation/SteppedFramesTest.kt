package com.kintmin.presentation.animation

import androidx.compose.runtime.BroadcastFrameClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SteppedFramesTest {

    private val frameNanos = 1_000_000_000L / 60

    @Test
    fun `60Hz 화면에서 초당 30번만 부르고, 늦게 시작한 움직임도 같은 프레임에서 바뀐다`() = runTest(StandardTestDispatcher()) {
        val clock = BroadcastFrameClock()
        var frame = 0
        val first = mutableListOf<Int>()
        val late = mutableListOf<Int>()
        val jobs = listOf(
            launch(clock) { onSteppedFrames { first += frame; true } },
            launch(clock) {
                // 한 프레임 늦게 시작한다.
                clock.withFrameNanos {}
                onSteppedFrames { late += frame; true }
            },
        )
        runCurrent()
        for (i in 0 until 60) {
            frame = i
            clock.sendFrame(1_000_000_000L + i * frameNanos)
            runCurrent()
        }
        jobs.forEach { it.cancel() }

        assertTrue(first.size in 29..30)
        assertTrue(first.zipWithNext().all { (a, b) -> b - a >= 2 })
        assertFalse(late.isEmpty())
        assertTrue(first.containsAll(late))
    }

    @Test
    fun `false 를 돌려주면 멈춘다`() = runTest(StandardTestDispatcher()) {
        val clock = BroadcastFrameClock()
        var calls = 0
        val job = launch(clock) { onSteppedFrames { calls++; calls < 3 } }
        runCurrent()
        for (i in 0 until 20) {
            clock.sendFrame(1_000_000_000L + i * frameNanos)
            runCurrent()
        }
        assertEquals(3, calls)
        assertFalse(job.isActive)
    }
}
