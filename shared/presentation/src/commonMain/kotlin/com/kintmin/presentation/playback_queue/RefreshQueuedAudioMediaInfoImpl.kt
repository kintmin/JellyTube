package com.kintmin.presentation.playback_queue

import com.kintmin.domain.audio_media.port.RefreshQueuedAudioMediaInfo
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.presentation.port.PlaybackController
import com.kintmin.presentation.port.model.toMediaControlData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** **[scope] 는 메인 디스패처여야 한다.** 재생 포트 구현이 양 플랫폼 모두 메인 스레드 전용이다. */
class RefreshQueuedAudioMediaInfoImpl(
    private val playbackController: PlaybackController,
    private val fetchAudioMediaDetailFlowUseCase: FetchAudioMediaDetailFlowUseCase,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) : RefreshQueuedAudioMediaInfo {

    // 하나씩 읽고 싣는다. 잇단 저장이 따로 읽으면 먼저 읽은 옛 값이 나중에 큐를 덮을 수 있다.
    private val requests = Channel<Int>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (audioMediaId in requests) {
                if (!playbackController.isQueued(audioMediaId)) continue
                val audioMedia = fetchAudioMediaDetailFlowUseCase(audioMediaId).first().firstOrNull()?.audioMedia ?: continue
                playbackController.tryUpdateMediaInfo(mediaId = audioMediaId, mediaItem = audioMedia.toMediaControlData())
            }
        }
    }

    override fun invoke(audioMediaId: Int) {
        requests.trySend(audioMediaId)
    }
}
