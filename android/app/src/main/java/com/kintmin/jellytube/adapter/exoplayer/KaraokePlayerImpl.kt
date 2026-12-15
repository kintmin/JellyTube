package com.kintmin.jellytube.adapter.exoplayer

import com.kintmin.data.local_file.audioLocationUri
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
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
import com.kintmin.presentation.port.playback.KaraokePlayer
import com.kintmin.presentation.port.playback.GuideToneMixer
import java.io.File

@OptIn(UnstableApi::class)
internal class KaraokePlayerImpl(
    private val appContext: Context,
) : KaraokePlayer {

    private val mixer = GuideToneMixer()
    private val processor = GuideToneAudioProcessor(mixer)
    private var player: ExoPlayer? = null
    private var audioFileFullPath: String? = null
    private var preview: AudioTrack? = null

    // Player.isPlaying 은 버퍼링 중에 false 라, 누른 직후에 읽으면 재생을 멈춘 것으로 보인다.
    // 재생 오류가 나면 playWhenReady 는 남은 채 IDLE 로 떨어진다.
    override val isPlaying: Boolean
        get() = player?.let {
            it.playWhenReady && it.playbackState != Player.STATE_ENDED && it.playbackState != Player.STATE_IDLE
        } == true

    override val currentPositionMs: Long?
        get() = player?.currentPosition

    override fun play(audioFileFullPath: String, notes: List<PitchNote>, startAtMs: Long) {
        val current = player ?: ExoPlayer.Builder(appContext, GuideRenderersFactory(appContext, processor)).build()
            .also { player = it }
        mixer.notes = notes
        if (this.audioFileFullPath != audioFileFullPath) {
            this.audioFileFullPath = audioFileFullPath
            current.setMediaItem(MediaItem.fromUri(audioLocationUri(audioFileFullPath)))
            current.prepare()
        } else if (current.playbackState == Player.STATE_IDLE) {
            // 재생 오류로 내려간 재생기는 다시 준비해야 소리가 난다.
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

    override fun setNotes(notes: List<PitchNote>) {
        mixer.notes = notes
    }

    override fun previewNote(midi: Int) {
        val samples = mixer.previewSamples(midi)
        preview?.release()
        preview = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(GuideToneMixer.PREVIEW_SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * Float.SIZE_BYTES)
            .build()
            .also {
                it.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
                it.play()
            }
    }

    override fun setGuideVolume(volume: Float) {
        mixer.volume = volume
    }

    override fun setOriginalVolume(volume: Float) {
        processor.originalVolume = volume.coerceIn(0f, 1f)
    }

    override fun release() {
        player?.release()
        player = null
        audioFileFullPath = null
        preview?.release()
        preview = null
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
