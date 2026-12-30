package com.kintmin.domain.melody_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote

/** 음표 레이어 하나를 앞에서부터 이어서 소리로 만든다. 한 스레드에서만 쓴다. */
internal interface NoteSynth {

    /** 마지막 음의 여운까지 담는 길이. */
    val lengthFrames: Long

    val isSilent: Boolean

    /** 옮긴 자리에서 이미 울리고 있을 음까지 되짚어 만들고, 그 앞의 소리는 버린다. */
    fun seekTo(targetFrame: Long)

    /** 좌우를 번갈아 담은 [out] 에 [volume] 을 곱해 더한다. */
    fun addTo(out: FloatArray, frameCount: Int, volume: Float)

    /** 악보와 따로 [pitch] 를 울린다. 울리던 음은 놓는다. null 이면 놓기만 한다. */
    fun hold(pitch: Double?)
}

internal fun noteSynthOf(instrument: MelodyInstrument, notes: List<MelodyNote>, bpm: Double, sampleRate: Int): NoteSynth =
    when (instrument) {
        MelodyInstrument.PIANO -> PianoSynth(notes, bpm, sampleRate)
        MelodyInstrument.BASS_GUITAR -> BlockSynth(notes, bpm, sampleRate, BassGuitarVoice.TAIL_SECONDS) { BassGuitarVoice(sampleRate) }
        MelodyInstrument.ACOUSTIC_DRUMS -> BlockSynth(notes, bpm, sampleRate, AcousticDrumVoice.TAIL_SECONDS) { AcousticDrumVoice(sampleRate) }
        else -> ChipSynth(checkNotNull(instrument.patch), notes, bpm, sampleRate)
    }
