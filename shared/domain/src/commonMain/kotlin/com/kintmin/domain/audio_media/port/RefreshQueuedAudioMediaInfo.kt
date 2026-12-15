package com.kintmin.domain.audio_media.port

/** 재생 큐는 곡을 걸 때의 사본이라, 바뀐 곡의 제목·그림을 큐에 다시 싣는다. 재생 중인 곡을 다시 걸지는 않는다. */
interface RefreshQueuedAudioMediaInfo {

    operator fun invoke(audioMediaId: Int)
}
