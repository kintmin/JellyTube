package com.kintmin.jellytube.service.playback

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.kintmin.domain.listen_history.model.ListenStartReason
import com.kintmin.jellytube.intent.mediaSessionPendingIntent
import com.kintmin.presentation.app_scope.ListenHistoryRecorder
import com.kintmin.presentation.app_scope.PlaybackLog
import com.kintmin.presentation.app_scope.UnavailableAudioRecorder
import com.kintmin.presentation.port.playback.PlaybackController
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class PlaybackService : MediaSessionService(), KoinComponent {

    private val playbackLog: PlaybackLog by inject()
    private val listenHistoryRecorder: ListenHistoryRecorder by inject()
    private val playbackController: PlaybackController by inject()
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
                        if (!isSourceMissing(error.errorCode, error.cause)) return
                        val audioMediaId = unavailableAudioMediaId(
                            mediaId = currentMediaItem?.mediaId,
                            sourceUri = currentMediaItem?.localConfiguration?.uri?.toString(),
                        )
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
                            listenHistoryRecorder.onCleared()
                        } else {
                            val change = listeningItemChangeOf(reason)
                            listenHistoryRecorder.onItemChanged(audioMediaId, change.startReason, change.restartsIfSame)
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        listenHistoryRecorder.onSoundingChanged(isPlaying)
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
            // 알림·잠금 화면·이어폰의 이전 버튼은 앱 화면을 거치지 않는다. 곡 처음으로 가면 구간이 시작점으로
            // 되돌려 이전 곡으로 넘어갈 수 없으니 여기서 푼다.
            playbackController.clearRepeatRange()
            player.currentMediaItem?.mediaId?.toIntOrNull()?.let {
                listenHistoryRecorder.onItemChanged(it, ListenStartReason.USER_SELECTED, restartsIfSame = true)
            }
        }
        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(mediaSessionPendingIntent())
            .build()
    }

    override fun onDestroy() {
        mediaSession?.run {
            // 내려가는 재생기는 마지막 사건을 알려 주지 않는다. 듣던 시간을 여기서 마감한다.
            listenHistoryRecorder.onCleared()
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
