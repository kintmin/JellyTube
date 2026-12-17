package com.kintmin.presentation.app_scope

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.listen_history.model.AudioMediaListening
import com.kintmin.domain.listen_history.model.ListenKey
import com.kintmin.domain.listen_history.model.ListenRecord
import com.kintmin.domain.listen_history.model.ListenStartReason
import com.kintmin.domain.listen_history.model.ListenedAudioMedia
import com.kintmin.domain.listen_history.model.ListenedPlaylist
import com.kintmin.domain.listen_history.model.ListeningSummary
import com.kintmin.domain.listen_history.model.ListeningWrite
import com.kintmin.domain.listen_history.repository.ListenHistoryRepository
import com.kintmin.domain.listen_history.rule.ListeningSessionTracker
import com.kintmin.domain.playback.model.RepeatRangeState
import com.kintmin.presentation.port.playback.PlaybackController
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** 화면 없이 재생만 흘러가는 상황을 흉내 낸다. 시계는 테스트 스케줄러의 가상 시간이다. */
@OptIn(ExperimentalCoroutinesApi::class)
class ListenHistoryRecorderTest {

    private class FakeRepository : ListenHistoryRepository {
        val inserts = mutableListOf<ListeningWrite.Insert>()
        val updates = mutableListOf<Pair<ListenKey, Long>>()
        var insertGate: CompletableDeferred<Unit>? = null
        var insertResult: (ListeningWrite.Insert) -> Result<ListenKey?> =
            { Result.success(ListenKey(id = it.sessionId + 100, startedAtMillis = it.startedAtMillis)) }

        override suspend fun insertListen(write: ListeningWrite.Insert): Result<ListenKey?> {
            insertGate?.await()
            inserts += write
            return insertResult(write)
        }

        override suspend fun updateListened(key: ListenKey, listenedMillis: Long): Result<Unit> {
            updates += key to listenedMillis
            return Result.success(Unit)
        }

        override fun hasAnyRecordFlow(): Flow<Boolean> = error("쓰지 않는다")
        override fun getSummaryFlow(startMillis: Long, endMillis: Long): Flow<ListeningSummary> = error("쓰지 않는다")
        override fun getTopAudioMediaListFlow(startMillis: Long, endMillis: Long, limit: Int): Flow<List<ListenedAudioMedia>> = error("쓰지 않는다")
        override fun getStaleAudioMediaListFlow(beforeMillis: Long): Flow<List<ListenedAudioMedia>> = error("쓰지 않는다")
        override fun getUnheardAudioMediaListFlow(): Flow<List<AudioMedia>> = error("쓰지 않는다")
        override fun getTopPlaylistListFlow(startMillis: Long, endMillis: Long, limit: Int): Flow<List<ListenedPlaylist>> = error("쓰지 않는다")
        override fun getRecordListFlow(startMillis: Long, endMillis: Long): Flow<List<ListenRecord>> = error("쓰지 않는다")
        override fun getAudioMediaListeningFlow(audioMediaId: Int): Flow<AudioMediaListening> = error("쓰지 않는다")
    }

    private val repository = FakeRepository()
    private var playlistId: Int? = 7
    private var range = RepeatRangeState()
    private val playbackController: PlaybackController = mockk(relaxed = true) {
        every { currentPlaylistId } answers { playlistId }
        every { repeatRangeState } answers { range }
    }
    private val clock = object : Clock {
        override fun now() = Instant.fromEpochMilliseconds(1_000_000)
    }

    private fun TestScope.recorder() = ListenHistoryRecorder(
        repository = repository,
        playbackController = playbackController,
        tracker = ListeningSessionTracker(testScheduler.timeSource, clock),
        scope = backgroundScope,
    )

    private fun ListenHistoryRecorder.play(audioMediaId: Int, reason: ListenStartReason = ListenStartReason.USER_SELECTED) {
        onItemChanged(audioMediaId, reason, restartsIfSame = true)
        onSoundingChanged(true)
    }

    @Test
    fun `아무도 부르지 않아도 30초가 되면 적고 그 뒤 60초마다 고쳐 적는다`() = runTest {
        val recorder = recorder()
        recorder.play(1)

        advanceTimeBy(29.9.seconds)
        runCurrent()
        assertTrue(repository.inserts.isEmpty())

        advanceTimeBy(0.2.seconds)
        runCurrent()
        val insert = repository.inserts.single()
        assertEquals(1, insert.audioMediaId)
        assertEquals(7, insert.playlistId)
        assertEquals(30_000L, insert.listenedMillis)
        assertEquals(1_000_000L, insert.startedAtMillis)

        advanceTimeBy(120.seconds)
        runCurrent()
        assertEquals(listOf(90_000L, 150_000L), repository.updates.map { it.second })
        assertEquals(1, repository.inserts.size)
    }

    @Test
    fun `처음 적기가 끝나기 전에 온 고쳐 적기는 그 뒤에 같은 자리로 간다`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.insertGate = gate
        val recorder = recorder()
        recorder.play(1)
        advanceTimeBy(95.seconds)
        runCurrent()
        assertTrue(repository.updates.isEmpty())

        gate.complete(Unit)
        runCurrent()

        assertEquals(1, repository.inserts.size)
        assertEquals(listOf(ListenKey(100, 1_000_000) to 90_000L), repository.updates)
    }

    @Test
    fun `처음 적기가 실패한 세션은 고쳐 적지 않고 다음 세션은 다시 적는다`() = runTest {
        repository.insertResult = { Result.failure(IllegalStateException("디스크 오류")) }
        val recorder = recorder()
        recorder.play(1)
        advanceTimeBy(100.seconds)
        runCurrent()
        assertTrue(repository.updates.isEmpty())

        repository.insertResult = { Result.success(ListenKey(55, it.startedAtMillis)) }
        recorder.play(2)
        advanceTimeBy(100.seconds)
        runCurrent()

        assertEquals(listOf(1, 2), repository.inserts.map { it.audioMediaId })
        assertEquals(listOf(ListenKey(55, 1_000_000) to 90_000L), repository.updates)
    }

    @Test
    fun `그 사이 곡이 지워져 적지 못한 세션은 고쳐 적지 않는다`() = runTest {
        repository.insertResult = { Result.success(null) }
        val recorder = recorder()
        recorder.play(1)

        advanceTimeBy(200.seconds)
        runCurrent()

        assertTrue(repository.updates.isEmpty())
    }

    @Test
    fun `앞 곡의 마지막 고쳐 적기는 앞 곡 자리로 가고 뒤 곡과 섞이지 않는다`() = runTest {
        val recorder = recorder()
        recorder.play(1)
        advanceTimeBy(45.seconds)
        recorder.onItemChanged(2, ListenStartReason.AUTO_ADVANCE, restartsIfSame = true)
        advanceTimeBy(30.seconds)
        runCurrent()

        assertEquals(listOf(ListenKey(100, 1_000_000) to 45_000L), repository.updates)
        assertEquals(listOf(30_000L, 30_000L), repository.inserts.map { it.listenedMillis })
        assertEquals(ListenStartReason.AUTO_ADVANCE, repository.inserts.last().startReason)
    }

    @Test
    fun `구간 반복 중에 곡 끝을 넘어 같은 곡으로 돌아와도 한 번이다`() = runTest {
        val recorder = recorder()
        recorder.play(1)
        range = RepeatRangeState(mediaId = "1", startDuration = 170.seconds, endDuration = 180.seconds)
        repeat(20) {
            advanceTimeBy(10.seconds)
            recorder.onItemChanged(1, ListenStartReason.REPEAT, restartsIfSame = true)
        }
        recorder.onCleared()
        runCurrent()

        // 돈 시간은 빠짐없이 그 한 번에 쌓인다.
        assertEquals(1, repository.inserts.size)
        assertEquals(200_000L, repository.updates.last().second)
    }

    @Test
    fun `구간 반복 중이어도 사용자가 다시 고르면 새로 듣기다`() = runTest {
        val recorder = recorder()
        recorder.play(1)
        range = RepeatRangeState(mediaId = "1", startDuration = 10.seconds, endDuration = 20.seconds)
        advanceTimeBy(40.seconds)
        recorder.onItemChanged(1, ListenStartReason.USER_SELECTED, restartsIfSame = true)
        advanceTimeBy(40.seconds)
        runCurrent()

        assertEquals(2, repository.inserts.size)
    }

    @Test
    fun `구간의 시작점만 찍힌 동안은 반복으로 돌아온 것을 새로 듣기로 센다`() = runTest {
        val recorder = recorder()
        recorder.play(1)
        range = RepeatRangeState(mediaId = "1", startDuration = 10.seconds, endDuration = null)
        advanceTimeBy(40.seconds)
        recorder.onItemChanged(1, ListenStartReason.REPEAT, restartsIfSame = true)
        advanceTimeBy(40.seconds)
        runCurrent()

        assertEquals(2, repository.inserts.size)
    }

    @Test
    fun `듣던 곡을 이어 건 것은 같은 기록이고 플레이리스트도 처음 것 그대로다`() = runTest {
        val recorder = recorder()
        recorder.play(1)
        advanceTimeBy(20.seconds)
        playlistId = 9
        recorder.onItemChanged(1, ListenStartReason.USER_SELECTED, restartsIfSame = false)
        advanceTimeBy(20.seconds)
        runCurrent()

        val insert = repository.inserts.single()
        assertEquals(7, insert.playlistId)
        assertEquals(30_000L, insert.listenedMillis)
    }

    @Test
    fun `재생기가 내려가면 그때까지 들은 시간을 적는다`() = runTest {
        val recorder = recorder()
        recorder.play(1)
        advanceTimeBy(50.seconds)

        recorder.onCleared()
        runCurrent()

        assertEquals(listOf(50_000L), repository.updates.map { it.second })
    }
}
