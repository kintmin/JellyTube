package com.kintmin.presentation.listening_stats

import com.kintmin.domain.listening_stats.ListeningSessionTracker
import com.kintmin.domain.listening_stats.model.ListenKey
import com.kintmin.domain.listening_stats.model.ListenStartReason
import com.kintmin.domain.listening_stats.model.ListeningWrite
import com.kintmin.domain.listening_stats.repository.ListeningStatsRepository
import com.kintmin.presentation.port.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 재생기의 사건을 들은 기록으로 적는다. 화면과 무관하게 앱에 하나만 있다.
 *
 * 재생기 콜백이 오는 메인 스레드에서, 사건이 일어난 그 자리에서 부른다 — 판정이 부른 순간의 시각을 쓴다.
 */
class ListeningRecorder(
    private val repository: ListeningStatsRepository,
    private val playbackController: PlaybackController,
    private val tracker: ListeningSessionTracker = ListeningSessionTracker(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {

    private val writes = Channel<ListeningWrite>(Channel.UNLIMITED)
    private var tickJob: Job? = null

    init {
        // 쓰기를 한 줄로 세운다. 고쳐 적기는 처음 적기가 돌려준 자리를 알아야 한다.
        scope.launch {
            var sessionId: Long? = null
            var key: ListenKey? = null
            for (write in writes) {
                when (write) {
                    is ListeningWrite.Insert -> {
                        sessionId = write.sessionId
                        key = repository.insertListen(write).getOrNull()
                    }
                    is ListeningWrite.Update -> {
                        // 처음 적기가 실패했거나 곡이 지워져 적지 않은 세션은 고쳐 적을 자리가 없다.
                        val target = key?.takeIf { sessionId == write.sessionId } ?: continue
                        repository.updateListened(target, write.listenedMillis)
                    }
                }
            }
        }
    }

    /**
     * 재생기의 현재 곡이 정해졌다. [restartsIfSame] 은 같은 곡이 다시 걸렸을 때 처음부터 다시 듣는
     * 사건인지다 — 반복으로 돌아왔거나 사용자가 다시 골랐으면 참, 듣던 것을 이어 건 것이면 거짓이다.
     */
    fun onItemChanged(audioMediaId: Int, startReason: ListenStartReason, restartsIfSame: Boolean) {
        // 구간 반복 중에 곡 끝을 넘어 같은 곡으로 돌아온 것은 구간을 도는 것이지 새로 듣는 것이 아니다.
        val loopsInRange = startReason != ListenStartReason.USER_SELECTED && isRepeatRangeActive(audioMediaId)
        handle(
            tracker.itemChanged(
                audioMediaId = audioMediaId,
                playlistId = playbackController.currentPlaylistId,
                startReason = startReason,
                continuesIfSame = !restartsIfSame || loopsInRange,
            )
        )
    }

    /** 실제로 소리가 나는지가 바뀌었다. */
    fun onSoundingChanged(isSounding: Boolean) = handle(tracker.soundingChanged(isSounding))

    /** 현재 곡이 없어졌거나 재생기가 내려간다. */
    fun onCleared() = handle(tracker.cleared())

    private fun isRepeatRangeActive(audioMediaId: Int): Boolean {
        val range = playbackController.repeatRangeState
        return range.mediaId == audioMediaId.toString() && range.startDuration != null && range.endDuration != null
    }

    private fun handle(newWrites: List<ListeningWrite>) {
        newWrites.forEach { writes.trySend(it) }
        tickJob?.cancel()
        val deadline = tracker.nextDeadline() ?: return
        tickJob = scope.launch {
            delay(deadline)
            tickJob = null
            handle(tracker.tick())
        }
    }
}
