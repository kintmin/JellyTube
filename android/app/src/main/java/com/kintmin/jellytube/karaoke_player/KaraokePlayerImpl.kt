package com.kintmin.jellytube.karaoke_player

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
import com.kintmin.presentation.port.KaraokePlayer
import com.kintmin.presentation.port.model.GuideTone
import java.io.File

@OptIn(UnstableApi::class)
internal class KaraokePlayerImpl(
    private val appContext: Context,
) : KaraokePlayer {

    private val guide = GuideToneAudioProcessor()
    private var player: ExoPlayer? = null
    private var audioFileFullPath: String? = null
    private var preview: AudioTrack? = null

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

    override fun setNotes(notes: List<PitchNote>) {
        guide.notes = notes
    }

    override fun previewNote(midi: Int) {
        val samples = FloatArray((PREVIEW_SAMPLE_RATE * PREVIEW_MS / 1000).toInt())
        GuideTone(listOf(PitchNote(0, PREVIEW_MS, midi)), PREVIEW_SAMPLE_RATE).render(0, samples, samples.size)
        val gain = guide.guideGain
        for (i in samples.indices) samples[i] = (samples[i] * gain).coerceIn(-1f, 1f)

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
                    .setSampleRate(PREVIEW_SAMPLE_RATE)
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
        guide.volume = volume.coerceIn(0f, 1f)
    }

    override fun setOriginalVolume(volume: Float) {
        guide.originalVolume = volume.coerceIn(0f, 1f)
    }

    override fun release() {
        player?.release()
        player = null
        audioFileFullPath = null
        preview?.release()
        preview = null
    }

    private companion object {
        const val PREVIEW_SAMPLE_RATE = 44_100
        const val PREVIEW_MS = 400L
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
