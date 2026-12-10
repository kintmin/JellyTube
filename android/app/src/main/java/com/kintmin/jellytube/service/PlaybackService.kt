package com.kintmin.jellytube.service

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.kintmin.jellytube.intent.mediaSessionPendingIntent
import com.kintmin.presentation.playback_log.PlaybackLog
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class PlaybackService : MediaSessionService(), KoinComponent {

    private val playbackLog: PlaybackLog by inject()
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
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(mediaSessionPendingIntent())
            .build()
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
