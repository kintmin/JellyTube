package com.kintmin.jellytube.service

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.kintmin.domain.listening_stats.model.ListenStartReason
import com.kintmin.jellytube.intent.mediaSessionPendingIntent
import com.kintmin.presentation.listening_stats.ListeningRecorder
import com.kintmin.presentation.playback_log.PlaybackLog
import com.kintmin.presentation.playback_queue.UnavailableAudioRecorder
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** 기기 원본이 지워졌거나 권한을 잃었을 때 나는 오류. 이 곡만 넘기면 다음 곡은 재생된다. */
private val SOURCE_MISSING_ERROR_CODES = setOf(
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
    PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
)

class PlaybackService : MediaSessionService(), KoinComponent {

    private val playbackLog: PlaybackLog by inject()
    private val listeningRecorder: ListeningRecorder by inject()
    private val unavailableAudioRecorder: UnavailableAudioRecorder by inject()
    private var mediaSession: MediaSession? = null

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = mediaSession

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_GAME) // ducking 방지
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        playbackLog.failed(error.errorCodeName, currentMediaItem?.mediaId, error)
                        if (error.errorCode !in SOURCE_MISSING_ERROR_CODES) return
                        val audioMediaId = currentMediaItem?.mediaId?.toIntOrNull()
                        if (unavailableAudioRecorder.onSourceMissing(audioMediaId, mediaItemCount) && hasNextMediaItem()) {
                            seekToNextMediaItem()
                            prepare()
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            unavailableAudioRecorder.onReady(currentMediaItem?.mediaId?.toIntOrNull())
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val why = when (reason) {
                            Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT -> "반복"
                            Player.MEDIA_ITEM_TRANSITION_REASON_AUTO -> "다음 곡 자동"
                            Player.MEDIA_ITEM_TRANSITION_REASON_SEEK -> "곡 이동"
                            Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED -> "재생목록 바뀜"
                            else -> "reason=$reason"
                        }
                        playbackLog.songChanged(mediaItem?.mediaId, mediaItem?.mediaMetadata?.title?.toString(), why)

                        val audioMediaId = mediaItem?.mediaId?.toIntOrNull()
                        if (audioMediaId == null) {
                            listeningRecorder.onCleared()
                        } else {
                            val change = listeningItemChangeOf(reason)
                            listeningRecorder.onItemChanged(audioMediaId, change.startReason, change.restartsIfSame)
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        listeningRecorder.onSoundingChanged(isPlaying)
                    }

                    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                        val why = when (reason) {
                            Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST -> "사용자·리모컨"
                            Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS -> "오디오 포커스 잃음"
                            Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY -> "이어폰 빠짐"
                            Player.PLAY_WHEN_READY_CHANGE_REASON_REMOTE -> "원격"
                            Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM -> "곡 끝"
                            else -> "reason=$reason"
                        }
                        playbackLog.playStateChanged(playWhenReady, currentMediaItem?.mediaId, why)
                    }
                })
            }

        // https://developer.android.com/reference/androidx/media3/session/MediaSession.Callback
        val sessionPlayer = RestartDetectingPlayer(player) {
            player.currentMediaItem?.mediaId?.toIntOrNull()?.let {
                listeningRecorder.onItemChanged(it, ListenStartReason.USER_SELECTED, restartsIfSame = true)
            }
        }
        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(mediaSessionPendingIntent())
            .build()
    }

    override fun onDestroy() {
        mediaSession?.run {
            // 내려가는 재생기는 마지막 사건을 알려 주지 않는다. 듣던 시간을 여기서 마감한다.
            listeningRecorder.onCleared()
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
