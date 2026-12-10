package com.kintmin.ios.adapter

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.ios.bridge.IosGuideToneSource
import com.kintmin.ios.bridge.IosKaraokeEngine
import com.kintmin.ios.bridge.IosKaraokePlayerBridge
import com.kintmin.presentation.port.KaraokePlayer
import com.kintmin.presentation.port.model.GuideTone

internal class IosKaraokePlayer(
    private val bridge: IosKaraokePlayerBridge,
) : KaraokePlayer {

    private val guide = IosGuideToneSource()
    private var engine: IosKaraokeEngine? = null
    private var audioFileFullPath: String? = null
    private var originalVolume = 1f

    override val isPlaying: Boolean
        get() = engine?.isKaraokePlaying() == true

    override val currentPositionMs: Long?
        get() = engine?.karaokePositionMs()?.takeIf { it >= 0 }

    override fun play(audioFileFullPath: String, notes: List<PitchNote>, startAtMs: Long) {
        val current = engine()
        guide.notes = notes
        if (this.audioFileFullPath != audioFileFullPath) {
            if (!current.openKaraokeAudio(audioFileFullPath)) return
            this.audioFileFullPath = audioFileFullPath
        }
        current.playKaraoke(startAtMs)
    }

    override fun pause() {
        engine?.pauseKaraoke()
    }

    override fun seekTo(positionMs: Long) {
        engine?.seekKaraoke(positionMs)
    }

    override fun setNotes(notes: List<PitchNote>) {
        guide.notes = notes
    }

    override fun previewNote(midi: Int) {
        val samples = FloatArray((PREVIEW_SAMPLE_RATE * PREVIEW_MS / 1000).toInt())
        GuideTone(listOf(PitchNote(0, PREVIEW_MS, midi)), PREVIEW_SAMPLE_RATE).render(0, samples, samples.size)
        val gain = guide.gain
        for (i in samples.indices) samples[i] = (samples[i] * gain).coerceIn(-1f, 1f)
        engine().playKaraokePreview(samples, PREVIEW_SAMPLE_RATE)
    }

    override fun setGuideVolume(volume: Float) {
        guide.volume = volume.coerceIn(0f, 1f)
    }

    override fun setOriginalVolume(volume: Float) {
        originalVolume = volume.coerceIn(0f, 1f)
        engine?.setKaraokeOriginalVolume(originalVolume)
    }

    override fun release() {
        engine?.releaseKaraokeEngine()
        engine = null
        audioFileFullPath = null
    }

    private fun engine(): IosKaraokeEngine = engine ?: bridge.createKaraokeEngine(guide).also {
        it.setKaraokeOriginalVolume(originalVolume)
        engine = it
    }

    private companion object {
        const val PREVIEW_SAMPLE_RATE = 44_100
        const val PREVIEW_MS = 400L
    }
}
