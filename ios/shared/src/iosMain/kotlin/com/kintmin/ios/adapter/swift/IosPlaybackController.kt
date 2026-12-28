package com.kintmin.ios.adapter.swift

import com.kintmin.domain.playback.model.RepeatRangeState
import com.kintmin.domain.playback.rule.PlaybackRange
import com.kintmin.domain.playback.rule.RepeatRange
import com.kintmin.ios.bridge.IosMediaControllerBridge
import com.kintmin.ios.bridge.IosMediaItem
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.playback.MediaControlData
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * iOS 재생 포트. 재생·큐·셔플·반복은 [IosMediaControllerBridge] 를 거쳐 Swift 엔진이 한다.
 *
 * 속도·피치는 이쪽이 기억한다. 플레이어에게 물으면 플랫폼마다 반올림이 달라 화면이 흔들린다.
 */
internal class IosPlaybackController(
    private val bridge: IosMediaControllerBridge,
    timeSource: TimeSource = TimeSource.Monotonic,
) : PlaybackController {

    private var currentPlaylistIdState: Int? = null
    private var playbackSpeedState = 1.0f
    private var playbackPitchSemitoneState = 0

    private val repeatRange = RepeatRange(timeSource)

    override fun initialize() = bridge.initializeMediaController()

    override val isPlaying: Boolean
        get() = bridge.isPlaying()

    override fun pause() = bridge.pause()

    override fun resume() = bridge.resume()

    override fun playPrevious() = bridge.playPrevious()

    override fun playNext() = bridge.playNext()

    override val hasNext: Boolean
        get() = bridge.hasNext()

    override val playingMediaItem: MediaControlData?
        get() = bridge.playingItem()?.toMediaControlData()

    override val playOrder: List<MediaControlData>
        get() = bridge.playOrder().map { it.toMediaControlData() }

    override val currentPlaylistId: Int?
        get() = currentPlaylistIdState

    override val currentPosition: Long?
        get() = bridge.currentPositionMillis()

    override val playbackDuration: Long?
        get() = bridge.durationMillis()

    override val playbackSpeed: Float
        get() = playbackSpeedState

    override val playbackPitchSemitone: Int
        get() = playbackPitchSemitoneState

    override val repeatRangeState: RepeatRangeState
        get() = repeatRange.stateFor(bridge.playingItem()?.mediaId)

    override fun seek(duration: Duration) = bridge.seek(duration.inWholeMilliseconds)

    override fun updateRepeatRange() {
        val mediaId = bridge.playingItem()?.mediaId ?: return
        repeatRange.update(mediaId, bridge.currentPositionMillis().milliseconds)
    }

    override fun clearRepeatRange() = repeatRange.clear()

    override fun repeatRangeIfNeeded() {
        val mediaId = bridge.playingItem()?.mediaId ?: return
        val target = repeatRange.returnTarget(mediaId, bridge.currentPositionMillis().milliseconds)
            ?: return
        bridge.seek(target.inWholeMilliseconds)
    }

    override fun playFromPlaylist(
        playlistId: Int,
        startMediaId: Int?,
        mediaControlDataList: List<MediaControlData>,
    ): Result<Unit> = runCatching {
        currentPlaylistIdState = playlistId
        bridge.play(
            playlistId = playlistId,
            startMediaId = startMediaId,
            items = mediaControlDataList.map { it.toIosMediaItem() },
        )
    }

    override fun skipTo(mediaId: Int) = bridge.skipTo(mediaId.toString())

    override fun isQueued(mediaId: Int): Boolean = bridge.containsItem(mediaId.toString())

    override fun clearQueue() {
        currentPlaylistIdState = null
        bridge.clearQueue()
    }

    override fun tryDeleteMediaItem(playlistId: Int, mediaId: Int): Result<Unit> = runCatching {
        if (currentPlaylistIdState != playlistId) return@runCatching
        bridge.removeItem(mediaId.toString())
    }

    override fun tryAddLastMediaItem(
        playlistId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit> = runCatching {
        if (currentPlaylistIdState != playlistId) return@runCatching
        bridge.addItem(mediaItem.toIosMediaItem(), atStart = false)
    }

    override fun tryAddFirstMediaItem(
        playlistId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit> = runCatching {
        if (currentPlaylistIdState != playlistId) return@runCatching
        bridge.addItem(mediaItem.toIosMediaItem(), atStart = true)
    }

    override fun tryReplaceMediaItem(
        mediaId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit> = runCatching {
        bridge.replaceItem(mediaId.toString(), mediaItem.toIosMediaItem())

        repeatRange.clearIfHeldBy(mediaId.toString())
    }

    override fun tryUpdateMediaInfo(
        mediaId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit> = runCatching {
        bridge.updateItemInfo(mediaId.toString(), mediaItem.toIosMediaItem())
    }

    override fun setShuffleMode(isShuffle: Boolean) = bridge.setShuffleMode(isShuffle)

    override fun setRepeatMode(isRepeat: Boolean) = bridge.setRepeatMode(isRepeat)

    override fun setPlaybackSpeed(speed: Float) {
        playbackSpeedState = PlaybackRange.clampSpeed(speed)
        bridge.setPlaybackSpeed(playbackSpeedState)
    }

    override fun setPlaybackPitchSemitone(semitone: Int) {
        playbackPitchSemitoneState = PlaybackRange.clampPitchSemitone(semitone)
        bridge.setPlaybackPitchSemitone(playbackPitchSemitoneState)
    }

    override fun setPlaybackVolume(volume: Float) = bridge.setVolume(volume.coerceIn(0f, 1f))
}

private fun MediaControlData.toIosMediaItem() = IosMediaItem(
    mediaId = mediaId,
    fileFullPath = mediaFileUri,
    title = mediaTitle,
    description = mediaDescription,
    artist = mediaArtist,
    durationMillis = mediaDurationMs,
    artworkFileFullPath = mediaArtworkFileUri,
)

private fun IosMediaItem.toMediaControlData() = MediaControlData(
    mediaId = mediaId,
    mediaFileUri = fileFullPath,
    mediaTitle = title,
    mediaDescription = description,
    mediaArtist = artist,
    mediaDurationMs = durationMillis,
    mediaArtworkFileUri = artworkFileFullPath,
)
