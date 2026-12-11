package com.kintmin.domain.listening_stats

import com.kintmin.domain.listening_stats.model.ListenStartReason
import com.kintmin.domain.listening_stats.model.ListeningWrite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TestTimeSource

class ListeningSessionTrackerTest {

    private val timeSource = TestTimeSource()
    private var wallClockMillis = 1_000_000L
    private val clock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(wallClockMillis)
    }
    private val tracker = ListeningSessionTracker(timeSource, clock)
    private val writes = mutableListOf<ListeningWrite>()

    private fun pass(duration: Duration) {
        timeSource += duration
        wallClockMillis += duration.inWholeMilliseconds
    }

    private fun play(
        mediaId: Int,
        playlistId: Int? = 7,
        reason: ListenStartReason = ListenStartReason.USER_SELECTED,
        continuesIfSame: Boolean = false,
    ) {
        writes += tracker.itemChanged(mediaId, playlistId, reason, continuesIfSame)
    }

    private fun sound(isSounding: Boolean) {
        writes += tracker.soundingChanged(isSounding)
    }

    private fun tick() {
        writes += tracker.tick()
    }

    private fun clear() {
        writes += tracker.cleared()
    }

    private val inserts get() = writes.filterIsInstance<ListeningWrite.Insert>()
    private val updates get() = writes.filterIsInstance<ListeningWrite.Update>()

    @Test
    fun `30초에 1밀리초 모자라게 듣고 넘기면 아무것도 적지 않는다`() {
        play(1)
        sound(true)
        pass(29_999.milliseconds)
        play(2)

        assertTrue(writes.isEmpty())
    }

    @Test
    fun `소리가 난 지 30초가 되면 한 번 적고 시작 시각은 처음 소리가 난 때다`() {
        play(1)
        pass(5.seconds)
        sound(true)
        val firstSoundAt = wallClockMillis
        pass(30.seconds)
        tick()

        assertEquals(
            listOf(ListeningWrite.Insert(0, firstSoundAt, 1, 7, 30_000, ListenStartReason.USER_SELECTED)),
            writes,
        )
    }

    @Test
    fun `멈춘 시간은 30초에 들어가지 않는다`() {
        play(1)
        sound(true)
        pass(20.seconds)
        sound(false)
        pass(5.minutes)
        tick()
        assertTrue(writes.isEmpty())

        sound(true)
        pass(9_999.milliseconds)
        tick()
        assertTrue(writes.isEmpty())

        pass(1.milliseconds)
        tick()
        assertEquals(30_000L, inserts.single().listenedMillis)
    }

    @Test
    fun `tick 이 오기 전에 곡이 바뀌어도 30초를 넘겼으면 적는다`() {
        play(1)
        sound(true)
        pass(30_200.milliseconds)
        play(2)

        assertEquals(30_200L, inserts.single().listenedMillis)

        tick()
        assertEquals(1, writes.size)
    }

    @Test
    fun `tick 이 늦게 와도 그 순간까지 들은 시간으로 적는다`() {
        play(1)
        sound(true)
        pass(45.seconds)
        tick()

        assertEquals(45_000L, inserts.single().listenedMillis)
        assertEquals(60.seconds, tracker.nextDeadline())
    }

    @Test
    fun `곡이 바뀌면 앞 곡은 그 순간까지만 세고 뒤 곡은 그 순간부터 센다`() {
        play(1)
        sound(true)
        pass(40.seconds)
        play(2, reason = ListenStartReason.AUTO_ADVANCE)
        pass(29.seconds)
        tick()

        assertEquals(40_000L, inserts.single().listenedMillis)

        pass(1.seconds)
        tick()
        assertEquals(listOf(1, 2), inserts.map { it.audioMediaId })
        assertEquals(30_000L, inserts.last().listenedMillis)
        assertEquals(ListenStartReason.AUTO_ADVANCE, inserts.last().startReason)
    }

    @Test
    fun `소리가 나는 채 넘어온 곡의 시작 시각은 넘어온 때다`() {
        play(1)
        sound(true)
        pass(40.seconds)
        val changedAt = wallClockMillis
        play(2)
        pass(30.seconds)
        tick()

        assertEquals(changedAt, inserts.last().startedAtMillis)
    }

    @Test
    fun `같은 곡이 이어지는 사건은 새로 세지 않고 들은 시간과 플레이리스트를 지킨다`() {
        play(1, playlistId = 7)
        sound(true)
        pass(40.seconds)
        tick()
        play(1, playlistId = 9, continuesIfSame = true)
        pass(60.seconds)
        tick()

        assertEquals(1, inserts.size)
        assertEquals(7, inserts.single().playlistId)
        assertEquals(listOf(ListeningWrite.Update(0, 100_000)), updates)
    }

    @Test
    fun `이어지는 사건이라도 곡이 다르면 새로 센다`() {
        play(1)
        sound(true)
        pass(40.seconds)
        play(2, continuesIfSame = true)
        pass(30.seconds)
        tick()

        assertEquals(listOf(1, 2), inserts.map { it.audioMediaId })
    }

    @Test
    fun `듣지 않은 곡 위에서 곡이 바뀌면 아무것도 적지 않는다`() {
        play(1)
        play(2)
        play(1)
        clear()

        assertTrue(writes.isEmpty())
    }

    @Test
    fun `같은 곡을 처음부터 다시 들으면 앞의 것을 마감하고 다시 30초를 채워야 센다`() {
        play(1)
        sound(true)
        pass(50.seconds)
        tick()
        pass(5.seconds)
        play(1)

        assertEquals(listOf(ListeningWrite.Update(0, 55_000)), updates)

        pass(29.seconds)
        tick()
        assertEquals(1, inserts.size)

        pass(1.seconds)
        tick()
        assertEquals(listOf(0L, 1L), inserts.map { it.sessionId })
    }

    @Test
    fun `다시 듣기를 여러 번 눌러도 30초를 채우지 않으면 횟수가 늘지 않는다`() {
        play(1)
        sound(true)
        repeat(10) {
            pass(5.seconds)
            play(1)
        }

        assertTrue(writes.isEmpty())
    }

    @Test
    fun `같은 소리 상태가 다시 들어와도 시간이 겹쳐 세지지 않는다`() {
        play(1)
        sound(true)
        pass(10.seconds)
        sound(true)
        pass(20.seconds)
        sound(true)

        assertEquals(30_000L, inserts.single().listenedMillis)
    }

    @Test
    fun `소리가 1초 안에 돌아오면 들은 시간을 고쳐 적지 않는다`() {
        play(1)
        sound(true)
        pass(40.seconds)
        tick()
        repeat(10) {
            pass(3.seconds)
            sound(false)
            pass(200.milliseconds)
            tick()
            sound(true)
        }

        assertEquals(1, writes.size)
    }

    @Test
    fun `소리가 멈추고 1초가 지나면 들은 시간을 한 번만 고쳐 적는다`() {
        play(1)
        sound(true)
        pass(40.seconds)
        tick()
        pass(5.seconds)
        sound(false)
        assertEquals(1.seconds, tracker.nextDeadline())

        pass(1.seconds)
        tick()
        pass(10.minutes)
        tick()
        sound(false)

        assertEquals(listOf(ListeningWrite.Update(0, 45_000)), updates)
        assertNull(tracker.nextDeadline())
    }

    @Test
    fun `곡이 없을 때 소리 상태가 먼저 와도 적지 않고 뒤이은 곡이 그 상태를 이어받는다`() {
        sound(true)
        pass(10.minutes)
        assertTrue(writes.isEmpty())

        play(1)
        pass(30.seconds)
        tick()

        assertEquals(30_000L, inserts.single().listenedMillis)
    }

    @Test
    fun `멈춰 있는 동안에는 tick 이 아무것도 하지 않는다`() {
        play(1)
        pass(10.minutes)
        tick()

        assertTrue(writes.isEmpty())
        assertNull(tracker.nextDeadline())
    }

    @Test
    fun `소리가 끊겼다 같은 곡이 이어지면 같은 한 번이다`() {
        play(1)
        sound(true)
        pass(3.minutes)
        tick()
        sound(false)
        pass(1.minutes)
        tick()
        sound(true)
        pass(2.minutes)
        tick()

        assertEquals(1, inserts.size)
        assertEquals(300_000L, updates.last().listenedMillis)
    }

    @Test
    fun `소리가 끊긴 뒤 다시 듣기가 오면 새로 하나만 생긴다`() {
        play(1)
        sound(true)
        pass(3.minutes)
        sound(false)
        pass(1.minutes)
        play(1)
        sound(true)
        pass(30.seconds)
        tick()

        assertEquals(listOf(0L, 1L), inserts.map { it.sessionId })
        assertEquals(180_000L, inserts.first().listenedMillis)
    }

    @Test
    fun `곡이 없어지면 마감하고 같은 곡이 다시 와도 새로 센다`() {
        play(1)
        sound(true)
        pass(40.seconds)
        clear()
        assertEquals(40_000L, inserts.single().listenedMillis)
        assertNull(tracker.nextDeadline())

        play(1, continuesIfSame = true)
        sound(true)
        pass(30.seconds)
        tick()

        assertEquals(2, inserts.size)
    }

    @Test
    fun `곡이 없어지면 소리도 멈춘 것으로 친다`() {
        play(1)
        sound(true)
        clear()
        play(2)
        pass(10.minutes)
        tick()

        assertTrue(writes.isEmpty())
    }

    @Test
    fun `30초를 못 채운 채 곡이 없어지면 적지 않는다`() {
        play(1)
        sound(true)
        pass(29.seconds)
        clear()

        assertTrue(writes.isEmpty())
    }

    @Test
    fun `재생 중에는 소리 기준 60초마다 고쳐 적고 값은 줄지 않는다`() {
        play(1)
        sound(true)
        pass(30.seconds)
        tick()
        assertEquals(60.seconds, tracker.nextDeadline())

        pass(59.seconds)
        tick()
        assertTrue(updates.isEmpty())

        pass(1.seconds)
        tick()
        pass(60.seconds)
        tick()

        assertEquals(listOf(90_000L, 150_000L), updates.map { it.listenedMillis })
    }

    @Test
    fun `다음 마감은 30초까지 남은 소리 시간이다`() {
        play(1)
        assertNull(tracker.nextDeadline())

        sound(true)
        pass(12.seconds)

        assertEquals(18.seconds, tracker.nextDeadline())
    }

    @Test
    fun `배속과 무관하게 실제로 흐른 시간만 센다`() {
        play(1)
        sound(true)
        pass(30.seconds)
        tick()

        assertEquals(30_000L, inserts.single().listenedMillis)
    }

    @Test
    fun `저절로 넘어왔는데 같은 곡이면 반복으로 적고 다른 곡이면 자동으로 적는다`() {
        play(1)
        sound(true)
        pass(30.seconds)
        play(1, reason = ListenStartReason.AUTO_ADVANCE)
        pass(30.seconds)
        play(2, reason = ListenStartReason.AUTO_ADVANCE)
        pass(30.seconds)
        tick()

        assertEquals(
            listOf(ListenStartReason.USER_SELECTED, ListenStartReason.REPEAT, ListenStartReason.AUTO_ADVANCE),
            inserts.map { it.startReason },
        )
    }
}
