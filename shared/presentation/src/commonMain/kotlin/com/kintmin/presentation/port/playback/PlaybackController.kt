package com.kintmin.presentation.port.playback

import com.kintmin.domain.playback.model.RepeatRangeState
import com.kintmin.presentation.port.playback.MediaControlData
import kotlin.time.Duration

interface PlaybackController {

    fun initialize()

    val isPlaying: Boolean
    fun pause()
    fun resume()
    fun playPrevious()
    fun playNext()

    /** 반복 중이면 마지막 곡에서도 참이다. */
    val hasNext: Boolean

    val playingMediaItem: MediaControlData?

    /** 큐를 실제로 틀 순서대로. 섞기가 켜져 있으면 섞인 순서다. */
    val playOrder: List<MediaControlData>
    val currentPlaylistId: Int?
    val currentPosition: Long?
    val playbackDuration: Long?
    val playbackSpeed: Float
    val playbackPitchSemitone: Int
    val repeatRangeState: RepeatRangeState

    fun seek(duration: Duration)
    fun updateRepeatRange()
    fun clearRepeatRange()
    fun repeatRangeIfNeeded()

    fun playFromPlaylist(
        playlistId: Int,
        startMediaId: Int? = null,
        mediaControlDataList: List<MediaControlData>,
    ): Result<Unit>

    /** 지금 큐 안의 그 곡으로 건너뛰어 처음부터 튼다. 큐에 없으면 아무것도 하지 않는다. */
    fun skipTo(mediaId: Int)

    fun isQueued(mediaId: Int): Boolean

    /** 재생을 멈추고 큐를 통째로 비운다. 알림·잠금 화면의 곡 정보도 함께 사라진다. */
    fun clearQueue()

    fun tryDeleteMediaItem(
        playlistId: Int,
        mediaId: Int,
    ): Result<Unit>

    fun tryAddLastMediaItem(
        playlistId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit>
    fun tryAddFirstMediaItem(
        playlistId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit>

    fun tryReplaceMediaItem(
        mediaId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit>

    /** 재생은 그대로 두고 큐에 담긴 제목·그림 같은 표시 정보만 바꾼다. 재생 파일은 큐의 것을 쓴다. */
    fun tryUpdateMediaInfo(
        mediaId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit>

    fun setShuffleMode(isShuffle: Boolean)
    fun setRepeatMode(isRepeat: Boolean)
    fun setPlaybackSpeed(speed: Float)
    fun setPlaybackPitchSemitone(semitone: Int)

    /** 재생기 자체의 볼륨(0~1). 기기 볼륨이 아니다. */
    fun setPlaybackVolume(volume: Float)
}
