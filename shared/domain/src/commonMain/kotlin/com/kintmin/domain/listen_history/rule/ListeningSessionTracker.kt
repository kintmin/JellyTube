package com.kintmin.domain.listen_history.rule

import com.kintmin.domain.listen_history.model.ListenStartReason
import com.kintmin.domain.listen_history.model.ListeningWrite
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * 재생기의 사건을 받아 "한 번 들었다" 와 들은 시간을 판정한다.
 *
 * 스레드 안전하지 않다 — 재생기 콜백이 오는 한 스레드에서만 부른다. **사건이 일어난 그 자리에서
 * 동기로 불러야 한다.** 시각을 부른 순간에 재므로, 미뤄 부르면 앞 곡의 시간이 뒤 곡에 붙는다.
 */
class ListeningSessionTracker(
    private val timeSource: TimeSource = TimeSource.Monotonic,
    private val clock: Clock = Clock.System,
) {

    private class Session(
        val id: Long,
        val audioMediaId: Int,
        val playlistId: Int?,
        val startReason: ListenStartReason,
    ) {
        var closedSpans: Duration = Duration.ZERO
        var soundingSince: TimeMark? = null
        var silentSince: TimeMark? = null
        var startedAtMillis: Long? = null
        var writtenMillis: Long? = null

        val listened: Duration get() = closedSpans + (soundingSince?.elapsedNow() ?: Duration.ZERO)
    }

    private var session: Session? = null
    private var isSounding = false
    private var nextSessionId = 0L

    /**
     * 재생기의 현재 곡이 정해졌다.
     *
     * 곡이 바뀌었으면 언제나 새로 듣기다. 같은 곡일 때만 [continuesIfSame] 을 본다 — 듣던 것이
     * 이어지는 사건(같은 곡을 다시 건 것)이면 참, 처음부터 다시 듣는 사건이면 거짓이다.
     */
    fun itemChanged(
        audioMediaId: Int,
        playlistId: Int?,
        startReason: ListenStartReason,
        continuesIfSame: Boolean,
    ): List<ListeningWrite> {
        if (continuesIfSame && session?.audioMediaId == audioMediaId) return settle()

        // 저절로 넘어왔는데 같은 곡이면 한 곡을 되풀이한 것이다. 재생기에 따라 이것을 반복이라고 알리지 않는다.
        val isRepeat = startReason == ListenStartReason.AUTO_ADVANCE && session?.audioMediaId == audioMediaId
        val writes = close()
        val reason = if (isRepeat) ListenStartReason.REPEAT else startReason
        session = Session(nextSessionId++, audioMediaId, playlistId, reason).also {
            if (isSounding) it.startSounding()
        }
        return writes
    }

    /** 실제로 소리가 나는지. 재생 의도가 아니라 소리다 — 버퍼링과 끝난 상태는 거짓이다. */
    fun soundingChanged(isSounding: Boolean): List<ListeningWrite> {
        if (this.isSounding == isSounding) return settle()
        this.isSounding = isSounding

        val current = session ?: return emptyList()
        if (isSounding) {
            current.startSounding()
        } else {
            current.closedSpans = current.listened
            current.soundingSince = null
            current.silentSince = timeSource.markNow()
        }
        return settle()
    }

    /** 현재 곡이 없어졌다. 재생기가 내려갈 때도 이것으로 닫는다. */
    fun cleared(): List<ListeningWrite> {
        val writes = close()
        isSounding = false
        return writes
    }

    /** [nextDeadline] 이 지났을 때 부른다. 늦게 불러도 부른 순간 기준으로 다시 셈한다. */
    fun tick(): List<ListeningWrite> = settle()

    /** 다음에 [tick] 을 불러야 할 때까지 남은 시간. 기다릴 것이 없으면 null. */
    fun nextDeadline(): Duration? {
        val current = session ?: return null
        val written = current.writtenMillis
        val listened = current.listened
        val isSoundingNow = current.soundingSince != null
        val remaining = when {
            written == null -> if (isSoundingNow) COUNT_THRESHOLD - listened else return null
            isSoundingNow -> CHECKPOINT_INTERVAL - (listened - written.milliseconds)
            listened.inWholeMilliseconds > written ->
                SILENCE_SETTLE - (current.silentSince?.elapsedNow() ?: return null)
            else -> return null
        }
        return remaining.coerceAtLeast(Duration.ZERO)
    }

    private fun Session.startSounding() {
        soundingSince = timeSource.markNow()
        silentSince = null
        if (startedAtMillis == null) startedAtMillis = clock.now().toEpochMilliseconds()
    }

    /** 지금 적어야 할 것이 있으면 내놓는다. 모든 입력이 이것을 거친다 — tick 이 늦어도 놓치지 않는다. */
    private fun settle(): List<ListeningWrite> {
        val current = session ?: return emptyList()
        val listened = current.listened
        val written = current.writtenMillis
        return when {
            written == null -> if (listened >= COUNT_THRESHOLD) current.write(listened) else emptyList()
            current.soundingSince != null ->
                if (listened - written.milliseconds >= CHECKPOINT_INTERVAL) current.write(listened) else emptyList()
            (current.silentSince?.elapsedNow() ?: Duration.ZERO) >= SILENCE_SETTLE -> current.write(listened)
            else -> emptyList()
        }
    }

    private fun close(): List<ListeningWrite> {
        val current = session ?: return emptyList()
        session = null
        val listened = current.listened
        return if (current.writtenMillis != null || listened >= COUNT_THRESHOLD) current.write(listened) else emptyList()
    }

    private fun Session.write(listened: Duration): List<ListeningWrite> {
        val millis = listened.inWholeMilliseconds
        val written = writtenMillis
        if (written != null && millis <= written) return emptyList()
        writtenMillis = millis
        return listOf(
            if (written == null) {
                ListeningWrite.Insert(id, checkNotNull(startedAtMillis), audioMediaId, playlistId, millis, startReason)
            } else {
                ListeningWrite.Update(id, millis)
            }
        )
    }

    companion object {
        val COUNT_THRESHOLD = 30.seconds

        /** 재생 중 들은 시간을 고쳐 적는 간격. 강제 종료로 잃는 시간의 상한이다. */
        val CHECKPOINT_INTERVAL = 60.seconds

        /**
         * 소리가 멈추고 이만큼 지나야 들은 시간을 고쳐 적는다. 탐색과 구간 반복은 되감을 때마다 소리가
         * 잠깐 끊겨서, 바로 적으면 한 바퀴마다 쓰기가 나간다.
         */
        val SILENCE_SETTLE = 1.seconds
    }
}
