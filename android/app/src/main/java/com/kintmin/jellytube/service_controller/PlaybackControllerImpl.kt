package com.kintmin.jellytube.service_controller

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player.COMMAND_SET_VOLUME
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.kintmin.domain.audio_play_setting.PlaybackRange
import com.kintmin.domain.audio_play_setting.RepeatRange
import com.kintmin.domain.audio_play_setting.model.RepeatRangeState
import com.kintmin.jellytube.service.PlaybackService
import com.kintmin.jellytube.service_controller.mapper.toMediaControlData
import com.kintmin.jellytube.service_controller.mapper.toMediaItem
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import com.kintmin.presentation.port.PlaybackController
import com.kintmin.presentation.port.model.MediaControlData
import kotlin.math.pow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class PlaybackControllerImpl(
    private val appContext: Context,
    private val appLog: AppLog,
) : PlaybackController {

    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private var currentPlaylistIdState: Int? = null
    private var playbackSpeedState = 1.0f
    private var playbackPitchSemitoneState = 0
    private var isRepeatState = false
    private var isShuffleState = false
    private val repeatRange = RepeatRange()

    private fun getMediaController(): MediaController? {
        if (mediaController == null) initialize()
        return mediaController
    }

    override fun initialize() {
        if (mediaController != null || controllerFuture?.isDone == false && controllerFuture?.isCancelled == false) return

        val sessionToken = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(appContext, sessionToken).buildAsync().apply {
            addListener({
                runCatching {
                    mediaController = get().also {
                        applyPlaybackParameters(it)
                        // 연결 전에 받은 반복·셔플 설정도 연결되면 건다.
                        it.repeatMode = if (isRepeatState) REPEAT_MODE_ALL else REPEAT_MODE_OFF
                        it.shuffleModeEnabled = isShuffleState
                    }
                }.onFailure {
                    appLog.sendErrorLog(ErrorLog(LogTag.PLAYBACK, "MediaController 연결 실패", it))
                    controllerFuture = null
                }
            }, ContextCompat.getMainExecutor(appContext))
        }
    }

    override val isPlaying: Boolean
        get() = getMediaController()?.isPlaying ?: false

    override fun pause() {
        val mediaController = getMediaController() ?: return
        if (mediaController.isPlaying) {
            mediaController.pause()
        }
    }

    override fun resume() {
        val mediaController = getMediaController() ?: return
        if (!mediaController.isPlaying) {
            mediaController.play()
        }
    }

    override fun playPrevious() {
        val mediaController = getMediaController() ?: return
        // 앞부분을 지났으면 곡 처음으로 간다. 알림·잠금 화면의 이전 버튼과 같은 규칙이다.
        mediaController.seekToPrevious()
        if (!mediaController.isPlaying) {
            mediaController.play()
        }
    }

    override fun playNext() {
        val mediaController = getMediaController() ?: return
        mediaController.seekToNextMediaItem()
        if (!mediaController.isPlaying) {
            mediaController.play()
        }
    }

    override val hasNext: Boolean
        get() = getMediaController()?.hasNextMediaItem() ?: false

    override val playingMediaItem: MediaControlData?
        get() = getMediaController()?.currentMediaItem?.toMediaControlData()
    // 섞인 순서는 큐 인덱스 순서가 아니다. Timeline 의 다음 창을 따라 걸어야 나온다.
    override val playOrder: List<MediaControlData>
        get() {
            val mediaController = getMediaController() ?: return emptyList()
            val timeline = mediaController.currentTimeline
            val shuffle = mediaController.shuffleModeEnabled
            return generateSequence(timeline.getFirstWindowIndex(shuffle).takeIf { it != C.INDEX_UNSET }) {
                timeline.getNextWindowIndex(it, REPEAT_MODE_OFF, shuffle).takeIf { next -> next != C.INDEX_UNSET }
            }.map { mediaController.getMediaItemAt(it).toMediaControlData() }.toList()
        }
    override val currentPlaylistId: Int?
        get() = currentPlaylistIdState
    override val currentPosition: Long?
        get() = getMediaController()?.currentPosition
    override val playbackDuration: Long?
        get() = getMediaController()?.duration
    override val playbackSpeed: Float
        get() = playbackSpeedState
    override val playbackPitchSemitone: Int
        get() = playbackPitchSemitoneState
    override val repeatRangeState: RepeatRangeState
        get() = repeatRange.stateFor(playingMediaItem?.mediaId)

    override fun seek(duration: Duration) {
        getMediaController()?.seekTo(duration.inWholeMilliseconds)
    }

    override fun updateRepeatRange() {
        val mediaController = getMediaController() ?: return
        val mediaId = mediaController.currentMediaItem?.mediaId ?: return
        repeatRange.update(mediaId, mediaController.currentPosition.milliseconds)
    }

    override fun clearRepeatRange() = repeatRange.clear()

    override fun repeatRangeIfNeeded() {
        val mediaController = getMediaController() ?: return
        val mediaId = mediaController.currentMediaItem?.mediaId ?: return
        val target = repeatRange.rewindTarget(mediaId, mediaController.currentPosition.milliseconds)
            ?: return
        mediaController.seekTo(target.inWholeMilliseconds)
    }

    override fun playFromPlaylist(
        playlistId: Int,
        startMediaId: Int?,
        mediaControlDataList: List<MediaControlData>,
    ): Result<Unit> = runCatching {
        if (currentPlaylistIdState != playlistId) {
            currentPlaylistIdState = playlistId
            resetMediaItemList(mediaControlDataList).getOrThrow()
        } else if (queuedMediaIds() != mediaControlDataList.map { it.mediaId }) {
            // 듣는 동안 목록이 바뀌었다(곡 추가·순서 변경·비밀모드 종료). 새로 깔면 듣던 곡이 끊긴다.
            syncMediaItemList(mediaControlDataList).getOrThrow()
        }

        playbackPlaylist(startMediaId).getOrThrow()
    }

    override fun skipTo(mediaId: Int) {
        playbackPlaylist(mediaId)
    }

    override fun clearQueue() {
        currentPlaylistIdState = null
        val mediaController = getMediaController() ?: return
        mediaController.stop()
        mediaController.clearMediaItems()
    }

    override fun tryDeleteMediaItem(
        playlistId: Int,
        mediaId: Int,
    ): Result<Unit> = runCatching {
        if (currentPlaylistIdState == playlistId) {
            val mediaController = getMediaController() ?: return@runCatching
            val targetIndex = findMediaItem(mediaId).getOrThrow()
            mediaController.removeMediaItem(targetIndex)
        }
    }

    override fun tryAddLastMediaItem(
        playlistId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit> = runCatching {
        if (currentPlaylistIdState == playlistId) {
            val mediaController = getMediaController() ?: return@runCatching
            mediaController.addMediaItem(mediaItem.toMediaItem())
        }
    }

    override fun tryAddFirstMediaItem(
        playlistId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit> = runCatching {
        if (currentPlaylistIdState == playlistId) {
            val mediaController = getMediaController() ?: return@runCatching
            mediaController.addMediaItem(0, mediaItem.toMediaItem())
        }
    }

    override fun tryReplaceMediaItem(
        mediaId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit> = runCatching {
        val mediaController = getMediaController() ?: return@runCatching
        val targetIndex = findMediaItem(mediaId).getOrNull() ?: return@runCatching
        mediaController.replaceMediaItem(targetIndex, mediaItem.toMediaItem())

        repeatRange.clearIfHeldBy(mediaId.toString())
    }

    override fun isQueued(mediaId: Int): Boolean = findMediaItem(mediaId).isSuccess

    // 재생 파일이 같으면 ExoPlayer 가 다시 준비하지 않고 정보만 바꾼다. 그래서 파일은 큐의 것을 둔다.
    override fun tryUpdateMediaInfo(
        mediaId: Int,
        mediaItem: MediaControlData,
    ): Result<Unit> = runCatching {
        val mediaController = getMediaController() ?: return@runCatching
        val targetIndex = findMediaItem(mediaId).getOrNull() ?: return@runCatching
        val updated = mediaController.getMediaItemAt(targetIndex).buildUpon()
            .setMediaMetadata(mediaItem.toMediaItem().mediaMetadata)
            .build()
        mediaController.replaceMediaItem(targetIndex, updated)
    }

    override fun setShuffleMode(isShuffle: Boolean) {
        isShuffleState = isShuffle
        val mediaController = getMediaController() ?: return
        if (mediaController.shuffleModeEnabled == isShuffle) return
        mediaController.shuffleModeEnabled = isShuffle
        mediaController.prepare()
    }

    override fun setRepeatMode(isRepeat: Boolean) {
        isRepeatState = isRepeat
        getMediaController()?.repeatMode = if (isRepeat) REPEAT_MODE_ALL else REPEAT_MODE_OFF
    }

    override fun setPlaybackSpeed(speed: Float) {
        playbackSpeedState = PlaybackRange.clampSpeed(speed)
        applyPlaybackParameters(getMediaController())
    }

    override fun setPlaybackPitchSemitone(semitone: Int) {
        playbackPitchSemitoneState = PlaybackRange.clampPitchSemitone(semitone)
        applyPlaybackParameters(getMediaController())
    }

    override fun setPlaybackVolume(volume: Float) {
        val mediaController = getMediaController() ?: return
        if (!mediaController.isCommandAvailable(COMMAND_SET_VOLUME)) return
        mediaController.volume = volume.coerceIn(0f, 1f)
    }

    private fun applyPlaybackParameters(mediaController: MediaController?) {
        mediaController?.playbackParameters = PlaybackParameters(
            playbackSpeedState,
            playbackPitchSemitoneState.toPitchFactor(),
        )
    }

    private fun Int.toPitchFactor(): Float {
        return 2.0.pow(this / 12.0).toFloat()
    }


    private fun playbackPlaylist(startMediaId: Int?) = runCatching {
        val mediaController = getMediaController() ?: return@runCatching

        startMediaId?.let {
            seekMediaItem(it).getOrThrow()
        }

        if (!mediaController.isPlaying) {
            mediaController.prepare()
            mediaController.play()
        }
    }

    private fun resetMediaItemList(audioMediaList: List<MediaControlData>) = runCatching {
        val mediaController = getMediaController() ?: return@runCatching
        if (mediaController.isPlaying) {
            mediaController.pause()
        }
        if (mediaController.mediaItemCount != 0) {
            mediaController.clearMediaItems()
        }
        mediaController.setMediaItems(audioMediaList.map {
            it.toMediaItem()
        })
    }

    /** 지금 곡은 그대로 두고 앞뒤만 목록대로 바꾼다. 지금 곡이 목록에 없으면 새로 깐다. */
    private fun syncMediaItemList(audioMediaList: List<MediaControlData>) = runCatching {
        val mediaController = getMediaController() ?: return@runCatching
        val keepIndex = audioMediaList.indexOfFirst { it.mediaId == mediaController.currentMediaItem?.mediaId }
        if (keepIndex < 0) {
            resetMediaItemList(audioMediaList).getOrThrow()
            return@runCatching
        }

        val mediaItems = audioMediaList.map { it.toMediaItem() }
        val currentIndex = mediaController.currentMediaItemIndex
        mediaController.removeMediaItems(currentIndex + 1, mediaController.mediaItemCount)
        mediaController.removeMediaItems(0, currentIndex)
        mediaController.addMediaItems(0, mediaItems.subList(0, keepIndex))
        mediaController.addMediaItems(mediaItems.subList(keepIndex + 1, mediaItems.size))
    }

    private fun queuedMediaIds(): List<String> {
        val mediaController = getMediaController() ?: return emptyList()
        return (0 until mediaController.mediaItemCount).map { mediaController.getMediaItemAt(it).mediaId }
    }

    private fun seekMediaItem(startMediaId: Int) = runCatching {
        val mediaController = getMediaController()!!
        val targetIndex = findMediaItem(startMediaId).getOrThrow()
        if (mediaController.isPlaying) {
            mediaController.pause()
        }
        mediaController.seekTo(targetIndex, 0)
    }

    private fun findMediaItem(mediaId: Int) = runCatching {
        val mediaController = getMediaController()!!
        (0 until (mediaController.mediaItemCount))
            .first { i -> mediaController.getMediaItemAt(i).mediaId == mediaId.toString() }
    }
}

