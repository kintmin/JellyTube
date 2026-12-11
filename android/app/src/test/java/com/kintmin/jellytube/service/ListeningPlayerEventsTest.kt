package com.kintmin.jellytube.service

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.kintmin.domain.listening_stats.ListeningSessionTracker
import com.kintmin.domain.listening_stats.model.ListenStartReason
import com.kintmin.domain.listening_stats.model.ListeningWrite
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TestTimeSource

class ListeningPlayerEventsTest {

    // region 전환 사유

    @Test
    fun `다음 곡으로 저절로 넘어간 것은 새로 듣기다`() {
        assertEquals(
            ListeningItemChange(ListenStartReason.AUTO_ADVANCE, restartsIfSame = true),
            listeningItemChangeOf(Player.MEDIA_ITEM_TRANSITION_REASON_AUTO),
        )
    }

    @Test
    fun `반복으로 같은 곡에 돌아온 것은 새로 듣기다`() {
        assertEquals(
            ListeningItemChange(ListenStartReason.REPEAT, restartsIfSame = true),
            listeningItemChangeOf(Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT),
        )
    }

    @Test
    fun `곡 이동은 같은 곡이어도 새로 듣기다`() {
        assertEquals(
            ListeningItemChange(ListenStartReason.USER_SELECTED, restartsIfSame = true),
            listeningItemChangeOf(Player.MEDIA_ITEM_TRANSITION_REASON_SEEK),
        )
    }

    @Test
    fun `목록만 바뀌고 같은 곡이 남은 것은 이어 듣기다`() {
        assertFalse(listeningItemChangeOf(Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED).restartsIfSame)
    }

    // endregion

    // region 재시작 명령

    private var index = 2
    private var item: MediaItem? = mockk()
    private var restarts = 0
    private val player: Player = mockk(relaxed = true) {
        every { currentMediaItemIndex } answers { index }
        every { currentMediaItem } answers { item }
    }
    private val sessionPlayer = RestartDetectingPlayer(player) { restarts++ }

    @Test
    fun `지금 곡의 자리로 곡 이동하면 다시 듣기다`() {
        sessionPlayer.seekTo(2, 0)
        sessionPlayer.seekToDefaultPosition(2)

        assertEquals(2, restarts)
        verify { player.seekTo(2, 0) }
        verify { player.seekToDefaultPosition(2) }
    }

    @Test
    fun `지금 곡의 자리와 함께 위치를 옮기는 것은 탐색이라 알리지 않는다`() {
        sessionPlayer.seekTo(2, 90_000)

        assertEquals(0, restarts)
        verify { player.seekTo(2, 90_000) }
    }

    @Test
    fun `다른 곡의 자리로 곡 이동하면 알리지 않는다 - 전환이 알린다`() {
        sessionPlayer.seekTo(3, 0)
        sessionPlayer.seekToDefaultPosition(0)

        assertEquals(0, restarts)
        verify { player.seekTo(3, 0) }
    }

    @Test
    fun `끝난 곡에서 재생을 누르면 다시 듣기다`() {
        sessionPlayer.seekToDefaultPosition()

        assertEquals(1, restarts)
    }

    @Test
    fun `이전을 눌러 지금 곡의 처음으로 돌아가면 다시 듣기다`() {
        sessionPlayer.seekToPrevious()

        assertEquals(1, restarts)
        verify { player.seekToPrevious() }
    }

    @Test
    fun `이전을 눌러 앞 곡으로 갔으면 알리지 않는다 - 전환이 알린다`() {
        every { player.seekToPrevious() } answers { index = 1 }

        sessionPlayer.seekToPrevious()

        assertEquals(0, restarts)
    }

    @Test
    fun `위치만 옮기는 명령은 알리지 않는다`() {
        sessionPlayer.seekTo(0L)
        sessionPlayer.seekTo(123_000L)
        sessionPlayer.seekBack()
        sessionPlayer.seekForward()
        sessionPlayer.play()
        sessionPlayer.pause()

        assertEquals(0, restarts)
        verify { player.seekTo(123_000L) }
    }

    @Test
    fun `곡을 넘기는 명령은 알리지 않는다 - 전환이 알린다`() {
        sessionPlayer.seekToNext()
        sessionPlayer.seekToNextMediaItem()
        sessionPlayer.seekToPreviousMediaItem()

        assertEquals(0, restarts)
    }

    @Test
    fun `걸린 곡이 없으면 알리지 않는다`() {
        item = null
        index = 0

        sessionPlayer.seekTo(0, 0)
        sessionPlayer.seekToDefaultPosition()
        sessionPlayer.seekToPrevious()

        assertEquals(0, restarts)
    }

    // endregion

    // region 재생기가 실제로 내는 사건 순서

    private val timeSource = TestTimeSource()
    private val tracker = ListeningSessionTracker(
        timeSource,
        object : Clock {
            override fun now() = Instant.fromEpochMilliseconds(1_000)
        },
    )
    private val writes = mutableListOf<ListeningWrite>()

    private fun transition(audioMediaId: Int?, reason: Int) {
        writes += if (audioMediaId == null) {
            tracker.cleared()
        } else {
            val change = listeningItemChangeOf(reason)
            tracker.itemChanged(audioMediaId, null, change.startReason, continuesIfSame = !change.restartsIfSame)
        }
    }

    private fun restart(audioMediaId: Int) {
        writes += tracker.itemChanged(audioMediaId, null, ListenStartReason.USER_SELECTED, continuesIfSame = false)
    }

    private fun sounding(isSounding: Boolean, lasting: Duration = Duration.ZERO) {
        writes += tracker.soundingChanged(isSounding)
        timeSource += lasting
        writes += tracker.tick()
    }

    private val inserts get() = writes.filterIsInstance<ListeningWrite.Insert>()

    @Test
    fun `새 목록을 깔아 첫 곡을 틀면 듣던 곡과 같아도 기록은 새로 하나다`() {
        transition(1, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        sounding(true, lasting = 40.seconds)

        // 멈춤 → 비우기 → 새 목록 → 첫 곡 자리로 이동 → 재생
        sounding(false)
        transition(null, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        transition(1, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        restart(1)
        sounding(true, lasting = 29.seconds)
        assertEquals(1, inserts.size)

        sounding(true, lasting = 1.seconds)
        assertEquals(2, inserts.size)
        // 앞 기록의 시간이 뒤 기록으로 넘어가지 않는다.
        assertEquals(listOf(40_000L, 30_000L), inserts.map { it.listenedMillis })
    }

    @Test
    fun `새 목록의 다른 자리 곡을 틀면 첫 곡은 기록되지 않는다`() {
        sounding(false)
        transition(null, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        transition(1, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        transition(5, Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
        sounding(true, lasting = 30.seconds)

        assertEquals(listOf(5), inserts.map { it.audioMediaId })
    }

    @Test
    fun `한 곡뿐인 목록에서 이전을 누르면 전환과 재시작이 함께 와도 기록은 하나씩이다`() {
        transition(1, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        sounding(true, lasting = 31.seconds)

        // 반복이 켜져 있으면 같은 곡으로의 곡 이동이 오고, 자리가 그대로라 재시작도 알린다.
        transition(1, Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
        restart(1)
        sounding(true, lasting = 31.seconds)

        assertEquals(2, inserts.size)
    }

    @Test
    fun `같은 곡의 파일을 바꿔 끼워도 기록은 이어진다`() {
        transition(1, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        sounding(true, lasting = 20.seconds)

        transition(1, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        sounding(true, lasting = 10.seconds)

        assertEquals(30_000L, inserts.single().listenedMillis)
        assertTrue(writes.filterIsInstance<ListeningWrite.Update>().isEmpty())
    }

    // endregion
}
