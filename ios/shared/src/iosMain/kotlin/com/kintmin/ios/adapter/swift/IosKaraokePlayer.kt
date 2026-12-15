package com.kintmin.ios.adapter.swift

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.ios.bridge.IosGuideToneSource
import com.kintmin.ios.bridge.IosKaraokeEngine
import com.kintmin.ios.bridge.IosKaraokePlayerBridge
import com.kintmin.presentation.port.playback.KaraokePlayer
import com.kintmin.presentation.port.playback.GuideToneMixer

internal class IosKaraokePlayer(
    private val bridge: IosKaraokePlayerBridge,
) : KaraokePlayer {

    private val mixer = GuideToneMixer()
    private val guide = IosGuideToneSource(mixer)
    private var engine: IosKaraokeEngine? = null
    private var audioFileFullPath: String? = null
    private var originalVolume = 1f

    override val isPlaying: Boolean
        get() = engine?.isKaraokePlaying() == true

    override val currentPositionMs: Long?
        get() = engine?.karaokePositionMs()?.takeIf { it >= 0 }

    override fun play(audioFileFullPath: String, notes: List<PitchNote>, startAtMs: Long) {
        val current = engine()
        mixer.notes = notes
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
        mixer.notes = notes
    }

    override fun previewNote(midi: Int) {
        engine().playKaraokePreview(mixer.previewSamples(midi), GuideToneMixer.PREVIEW_SAMPLE_RATE)
    }

    override fun setGuideVolume(volume: Float) {
        mixer.volume = volume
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
}
