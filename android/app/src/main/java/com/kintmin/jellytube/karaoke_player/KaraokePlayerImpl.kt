package com.kintmin.jellytube.karaoke_player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.presentation.port.KaraokePlayer
import java.io.File

@OptIn(UnstableApi::class)
internal class KaraokePlayerImpl(
    private val appContext: Context,
) : KaraokePlayer {

    private val guide = GuideToneAudioProcessor()
    private var player: ExoPlayer? = null
    private var audioFileFullPath: String? = null

    // Player.isPlaying 은 버퍼링 중에 false 라, 누른 직후에 읽으면 재생을 멈춘 것으로 보인다.
    override val isPlaying: Boolean
        get() = player?.let { it.playWhenReady && it.playbackState != Player.STATE_ENDED } == true

    override val currentPositionMs: Long?
        get() = player?.currentPosition

    override fun play(audioFileFullPath: String, notes: List<PitchNote>, startAtMs: Long) {
        val current = player ?: ExoPlayer.Builder(appContext, GuideRenderersFactory(appContext, guide)).build()
            .also { player = it }
        guide.notes = notes
        if (this.audioFileFullPath != audioFileFullPath) {
            this.audioFileFullPath = audioFileFullPath
            current.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(audioFileFullPath))))
            current.prepare()
        }
        current.seekTo(startAtMs)
        current.play()
    }

    override fun pause() {
        player?.pause()
    }

    override fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
    }

    override fun setGuideVolume(volume: Float) {
        guide.volume = volume.coerceIn(0f, 1f)
    }

    override fun setOriginalVolume(volume: Float) {
        guide.originalVolume = volume.coerceIn(0f, 1f)
    }

    override fun release() {
        player?.release()
        player = null
        audioFileFullPath = null
    }

    private class GuideRenderersFactory(
        context: Context,
        private val processor: GuideToneAudioProcessor,
    ) : DefaultRenderersFactory(context) {

        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioOutputPlaybackParams: Boolean,
        ): AudioSink = DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
            .setAudioProcessors(arrayOf(processor))
            .build()
    }
}
