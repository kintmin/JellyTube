package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName

private val C = PitchName(PitchLetter.C)
private val D_FLAT = PitchName(PitchLetter.D, accidental = -1)
private val D = PitchName(PitchLetter.D)
private val E = PitchName(PitchLetter.E)
private val F = PitchName(PitchLetter.F)
private val G = PitchName(PitchLetter.G)
private val A_FLAT = PitchName(PitchLetter.A, accidental = -1)
private val A = PitchName(PitchLetter.A)
private val B_FLAT = PitchName(PitchLetter.B, accidental = -1)

/** 이 시대나 장르의 한 소절. 화음과 잇는 법, 치는 법을 한꺼번에 들려준다. */
val ChordStyle.example: ChordSample.Varied
    get() = when (this) {
        ChordEra.BAROQUE -> exampleOf(
            ChordVariation(pattern = ChordPattern.PRELUDE, tempo = ChordTempo.SLOW),
            Chord(C, ChordKind.MAJOR), Chord(D, ChordKind.MINOR), Chord(G, ChordKind.DOMINANT_7), Chord(C, ChordKind.MAJOR),
        )
        ChordEra.CLASSICAL -> exampleOf(
            ChordVariation(pattern = ChordPattern.ALBERTI_BASS, tempo = ChordTempo.MODERATE),
            Chord(C, ChordKind.MAJOR), Chord(F, ChordKind.MAJOR), Chord(G, ChordKind.DOMINANT_7), Chord(C, ChordKind.MAJOR),
        )
        ChordEra.ROMANTIC -> exampleOf(
            ChordVariation(pattern = ChordPattern.NOCTURNE, tempo = ChordTempo.SLOW),
            Chord(C, ChordKind.MAJOR), Chord(A_FLAT, ChordKind.MAJOR), Chord(F, ChordKind.MINOR), Chord(G, ChordKind.DOMINANT_9),
            Chord(C, ChordKind.MAJOR),
        )
        ChordEra.IMPRESSIONIST -> exampleOf(
            ChordVariation(ChordSubstitution.PLANING, pattern = ChordPattern.UP_AND_DOWN, tempo = ChordTempo.RELAXED),
            Chord(C, ChordKind.DOMINANT_9), Chord(B_FLAT, ChordKind.DOMINANT_9), Chord(A_FLAT, ChordKind.DOMINANT_9),
            Chord(B_FLAT, ChordKind.DOMINANT_9),
        )
        ChordEra.MODERN -> exampleOf(
            ChordVariation(pattern = ChordPattern.DISPLACEMENT, tempo = ChordTempo.RELAXED),
            Chord(C, ChordKind.AUGURS), Chord(C, ChordKind.AUGURS), Chord(D_FLAT, ChordKind.AUGURS), Chord(C, ChordKind.AUGURS),
        )
        ChordGenre.JAZZ -> exampleOf(
            ChordVariation(pattern = ChordPattern.CHARLESTON, tempo = ChordTempo.FAST, bassLine = ChordBassLine.WALKING),
            Chord(D, ChordKind.MINOR_9), Chord(G, ChordKind.DOMINANT_13), Chord(C, ChordKind.MAJOR_9),
            Chord(A, ChordKind.DOMINANT_7_FLAT_9),
        )
        ChordGenre.BLUES -> exampleOf(
            ChordVariation(pattern = ChordPattern.SWING, tempo = ChordTempo.RELAXED),
            Chord(C, ChordKind.DOMINANT_7), Chord(F, ChordKind.DOMINANT_9), Chord(C, ChordKind.DOMINANT_7),
            Chord(G, ChordKind.DOMINANT_7_SHARP_9),
        )
        ChordGenre.POP -> exampleOf(
            ChordVariation(pattern = ChordPattern.TRESILLO, tempo = ChordTempo.MODERATE),
            Chord(C, ChordKind.MAJOR), Chord(G, ChordKind.MAJOR), Chord(A, ChordKind.MINOR), Chord(F, ChordKind.MAJOR),
        )
        ChordGenre.BALLAD -> exampleOf(
            ChordVariation(pattern = ChordPattern.UP_AND_DOWN, tempo = ChordTempo.SLOW),
            Chord(C, ChordKind.ADD_9), Chord(G, ChordKind.SUS_4), Chord(A, ChordKind.MINOR_7), Chord(F, ChordKind.MAJOR_7),
        )
        ChordGenre.ROCK -> exampleOf(
            ChordVariation(pattern = ChordPattern.PULSE, tempo = ChordTempo.FAST),
            Chord(C, ChordKind.POWER), Chord(B_FLAT, ChordKind.POWER), Chord(F, ChordKind.POWER), Chord(C, ChordKind.POWER),
        )
        ChordGenre.SOUL -> exampleOf(
            ChordVariation(pattern = ChordPattern.OFF_BEAT, tempo = ChordTempo.RELAXED),
            Chord(C, ChordKind.MINOR_9), Chord(F, ChordKind.DOMINANT_13), Chord(C, ChordKind.MINOR_9),
            Chord(B_FLAT, ChordKind.DOMINANT_9_SUS_4),
        )
        ChordGenre.SCREEN -> exampleOf(
            ChordVariation(pattern = ChordPattern.OSTINATO, tempo = ChordTempo.RELAXED),
            Chord(C, ChordKind.MINOR_ADD_9), Chord(A_FLAT, ChordKind.MINOR_ADD_9), Chord(C, ChordKind.MINOR_ADD_9),
            Chord(E, ChordKind.MAJOR),
        )
    }

private fun exampleOf(variation: ChordVariation, vararg chords: Chord) =
    ChordSample.Varied(progressionOf(chords.toList()), variation)
