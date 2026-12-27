package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneRhythm

/**
 * 느낌에 어울리는 굴곡. 앞에 있는 것이 더 어울린다. 밝음, 포근함, 슬픔, 긴장, 무서움은 정서와 가락을 짝지은 듣기 실험들을 모은
 * 표(Nikolsky 2020, 표 3)의 기쁨, 다정함, 슬픔, 화, 두려움을 따르고, 나머지는 흔히 쓰이는 방식이다.
 */
internal val ChordFeeling.tuneContours: List<TuneContour>
    get() = when (this) {
        ChordFeeling.BRIGHT -> listOf(TuneContour.RISE, TuneContour.ARCH, TuneContour.WAVE)
        ChordFeeling.COZY -> listOf(TuneContour.WAVE, TuneContour.RISE, TuneContour.ARCH)
        ChordFeeling.NOSTALGIC -> listOf(TuneContour.FALL, TuneContour.WAVE, TuneContour.ARCH)
        ChordFeeling.SAD -> listOf(TuneContour.FALL, TuneContour.WAVE, TuneContour.STAY)
        ChordFeeling.DREAMY -> listOf(TuneContour.WAVE, TuneContour.STAY, TuneContour.ARCH)
        ChordFeeling.COOL -> listOf(TuneContour.STAY, TuneContour.WAVE, TuneContour.FALL)
        ChordFeeling.GRAND -> listOf(TuneContour.RISE, TuneContour.ARCH, TuneContour.STAY)
        ChordFeeling.TENSE -> listOf(TuneContour.RISE, TuneContour.STAY, TuneContour.WAVE)
        ChordFeeling.SCARY -> listOf(TuneContour.STAY, TuneContour.RISE, TuneContour.WAVE)
        ChordFeeling.STRANGE -> listOf(TuneContour.WAVE, TuneContour.STAY, TuneContour.RISE)
    }

/** 느낌에 어울리는 리듬. 같은 표에서 기쁨은 짧고 길이가 뚜렷이 갈리는 음, 다정함과 슬픔은 긴 음과 쉼, 화는 당김음, 두려움은 짧은 음과 쉼이다. */
internal val ChordFeeling.tuneRhythms: List<TuneRhythm>
    get() = when (this) {
        ChordFeeling.BRIGHT -> listOf(TuneRhythm.BOUNCE, TuneRhythm.DOTTED, TuneRhythm.RUN)
        ChordFeeling.COZY -> listOf(TuneRhythm.LONG, TuneRhythm.TALK, TuneRhythm.SPARSE)
        ChordFeeling.NOSTALGIC -> listOf(TuneRhythm.TALK, TuneRhythm.SIGH, TuneRhythm.LONG)
        ChordFeeling.SAD -> listOf(TuneRhythm.SIGH, TuneRhythm.LONG, TuneRhythm.SPARSE)
        ChordFeeling.DREAMY -> listOf(TuneRhythm.SPARSE, TuneRhythm.LONG, TuneRhythm.SIGH)
        ChordFeeling.COOL -> listOf(TuneRhythm.PUSH, TuneRhythm.SPARSE, TuneRhythm.TALK)
        ChordFeeling.GRAND -> listOf(TuneRhythm.FANFARE, TuneRhythm.LONG, TuneRhythm.DOTTED)
        ChordFeeling.TENSE -> listOf(TuneRhythm.PUSH, TuneRhythm.RUN, TuneRhythm.FANFARE)
        ChordFeeling.SCARY -> listOf(TuneRhythm.SNEAK, TuneRhythm.SPARSE, TuneRhythm.RUN)
        ChordFeeling.STRANGE -> listOf(TuneRhythm.SNEAK, TuneRhythm.SPARSE, TuneRhythm.DOTTED)
    }
