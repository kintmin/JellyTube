package com.kintmin.domain.playback.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** 두 플랫폼의 `PlaybackController` 구현이 이것을 그대로 쓴다. */
class RepeatRangeTest {

    private val timeSource = TestTimeSource()
    private val repeatRange = RepeatRange(timeSource)

    /** [after] 만큼 지난 뒤 재생 위치 [at] 에서 누른다. */
    private fun press(at: Duration, after: Duration = 2.seconds) {
        timeSource += after
        repeatRange.update("1", at)
    }

    @Test
    fun `누를 때마다 시작점 끝점 해제로 돈다`() {
        press(1_000.milliseconds)
        assertEquals(1_000.milliseconds, repeatRange.stateFor("1").startDuration)
        assertNull(repeatRange.stateFor("1").endDuration)

        press(3_000.milliseconds)
        assertEquals(3_000.milliseconds, repeatRange.stateFor("1").endDuration)

        press(5_000.milliseconds)
        assertNull(repeatRange.stateFor("1").startDuration)
        assertNull(repeatRange.stateFor("1").endDuration)
    }

    @Test
    fun `시작점을 찍고 곧바로 다시 누르면 위치가 멀어도 구간이 풀린다`() {
        press(3_000.milliseconds)

        press(9_000.milliseconds, after = 1.milliseconds)

        assertNull(repeatRange.stateFor("1").startDuration)
        assertNull(repeatRange.stateFor("1").endDuration)
    }

    @Test
    fun `한참 지나 누르면 위치가 가까워도 끝점으로 잡는다`() {
        press(3_000.milliseconds)

        press(3_100.milliseconds)

        assertEquals(3_100.milliseconds, repeatRange.stateFor("1").endDuration)
    }

    @Test
    fun `멈춘 채 같은 자리에서 다시 누르면 구간이 풀린다`() {
        press(3_000.milliseconds)

        press(3_000.milliseconds, after = 5.seconds)

        assertNull(repeatRange.stateFor("1").startDuration)
        assertNull(repeatRange.stateFor("1").endDuration)
    }

    @Test
    fun `시작점보다 앞에서 누르면 구간이 풀린다`() {
        press(3_000.milliseconds)

        press(1_000.milliseconds)

        assertNull(repeatRange.stateFor("1").startDuration)
        assertNull(repeatRange.stateFor("1").endDuration)
    }

    @Test
    fun `곡이 바뀌면 구간이 풀린다`() {
        press(1_000.milliseconds)
        press(3_000.milliseconds)

        val state = repeatRange.stateFor("2")

        assertNull(state.mediaId)
        assertNull(state.startDuration)
    }

    @Test
    fun `끝점을 넘으면 시작점으로 되돌린다`() {
        press(1_000.milliseconds)
        press(3_000.milliseconds)

        assertEquals(1_000.milliseconds, repeatRange.returnTarget("1", 3_000.milliseconds))
        assertEquals(1_000.milliseconds, repeatRange.returnTarget("1", 3_001.milliseconds))
        assertNull(repeatRange.returnTarget("1", 2_999.milliseconds))
    }

    @Test
    fun `시작점보다 앞이면 시작점으로 옮긴다`() {
        press(10_000.milliseconds)
        press(20_000.milliseconds)

        assertEquals(10_000.milliseconds, repeatRange.returnTarget("1", 0.milliseconds))
        assertNull(repeatRange.returnTarget("1", 10_000.milliseconds))
    }

    @Test
    fun `시작점으로 옮긴 자리가 조금 앞이어도 다시 옮기지 않는다`() {
        press(10_000.milliseconds)
        press(20_000.milliseconds)

        assertNull(repeatRange.returnTarget("1", 9_999.milliseconds))
    }

    @Test
    fun `구간이 덜 잡혔으면 되돌리지 않는다`() {
        press(1_000.milliseconds)

        assertNull(repeatRange.returnTarget("1", 9_000.milliseconds))
    }

    @Test
    fun `잡아둔 곡이 교체되면 구간이 풀린다`() {
        press(1_000.milliseconds)
        press(3_000.milliseconds)

        repeatRange.clearIfHeldBy("2")
        assertEquals(1_000.milliseconds, repeatRange.stateFor("1").startDuration)

        repeatRange.clearIfHeldBy("1")
        assertNull(repeatRange.stateFor("1").startDuration)
    }
}
