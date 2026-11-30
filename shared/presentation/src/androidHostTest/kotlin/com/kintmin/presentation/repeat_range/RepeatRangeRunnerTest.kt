package com.kintmin.presentation.repeat_range

import com.kintmin.domain.audio_play_setting.RepeatRange
import com.kintmin.presentation.port.PlaybackController
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** 화면 없이 재생만 흘러가는 상황을 흉내 낸다. 되돌린 자리는 [seekedTo] 에 남는다. */
@OptIn(ExperimentalCoroutinesApi::class)
class RepeatRangeRunnerTest {

    private val timeSource = TestTimeSource()
    private val repeatRange = RepeatRange(timeSource)
    private var playingMediaId = "1"
    private var position: Duration = Duration.ZERO
    private var playing = true
    private val seekedTo = mutableListOf<Duration>()

    private val playbackController: PlaybackController = mockk(relaxed = true) {
        every { repeatRangeState } answers { repeatRange.stateFor(playingMediaId) }
        every { isPlaying } answers { playing }
        every { repeatRangeIfNeeded() } answers {
            repeatRange.rewindTarget(playingMediaId, position)?.let { seekedTo += it; position = it }
        }
    }

    private fun TestScope.runner() = RepeatRangeRunner(playbackController, backgroundScope)

    private fun press(at: Duration) {
        timeSource += 2.seconds
        position = at
        repeatRange.update(playingMediaId, at)
    }

    @Test
    fun `화면이 없어도 끝점을 넘으면 시작점으로 되돌린다`() = runTest {
        val runner = runner()
        press(1.seconds)
        press(3.seconds)
        position = 2.seconds
        runner.watch()
        runCurrent()

        position = 3_010.milliseconds
        advanceTimeBy(60.milliseconds)

        assertEquals(listOf(1.seconds), seekedTo)
    }

    @Test
    fun `곡이 바뀌면 화면이 없어도 그 자리에서 구간을 풀고 돌아와도 되살리지 않는다`() = runTest {
        val runner = runner()
        press(1.seconds)
        press(3.seconds)
        runner.watch()
        runCurrent()

        playingMediaId = "2"
        advanceTimeBy(60.milliseconds)
        playingMediaId = "1"

        assertNull(repeatRange.stateFor("1").startDuration)
    }

    @Test
    fun `끝점이 없는 동안에는 되돌릴 자리가 없어 묻지 않는다`() = runTest {
        val runner = runner()
        press(1.seconds)
        runner.watch()
        runCurrent()

        position = 9.seconds
        advanceTimeBy(5.seconds)

        verify(exactly = 0) { playbackController.repeatRangeIfNeeded() }
    }

    @Test
    fun `끝점이 없어도 곡이 바뀌면 구간을 풀어 돌아와도 되살리지 않는다`() = runTest {
        val runner = runner()
        press(1.seconds)
        runner.watch()
        runCurrent()

        playingMediaId = "2"
        advanceTimeBy(1_100.milliseconds)
        playingMediaId = "1"

        assertNull(repeatRange.stateFor("1").startDuration)
    }

    @Test
    fun `멈춘 동안은 드물게 묻고 다시 누르면 끝점을 지킨다`() = runTest {
        val runner = runner()
        press(1.seconds)
        press(3.seconds)
        position = 2.seconds
        playing = false
        runner.watch()
        runCurrent()
        advanceTimeBy(1.seconds)

        verify(atMost = 6) { playbackController.repeatRangeIfNeeded() }

        playing = true
        position = 3_010.milliseconds
        advanceTimeBy(260.milliseconds)

        assertEquals(listOf(1.seconds), seekedTo)
    }

    @Test
    fun `구간이 풀리면 돌기를 멈추고 다시 잡으면 또 돈다`() = runTest {
        val runner = runner()
        press(1.seconds)
        runner.watch()
        runCurrent()
        repeatRange.clear()
        advanceTimeBy(60.milliseconds)

        press(1.seconds)
        press(3.seconds)
        position = 2.seconds
        runner.watch()
        runCurrent()
        position = 3_010.milliseconds
        advanceTimeBy(60.milliseconds)

        assertEquals(listOf(1.seconds), seekedTo)
    }
}
