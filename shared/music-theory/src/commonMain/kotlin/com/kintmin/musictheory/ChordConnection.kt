package com.kintmin.musictheory

import com.kintmin.musictheory.PitchLetter.A
import com.kintmin.musictheory.PitchLetter.B
import com.kintmin.musictheory.PitchLetter.C
import com.kintmin.musictheory.PitchLetter.D
import com.kintmin.musictheory.PitchLetter.E
import com.kintmin.musictheory.PitchLetter.F
import com.kintmin.musictheory.PitchLetter.G

private const val FLAT = -1
private const val SHARP = 1

private operator fun PitchLetter.invoke(octave: Int, accidental: Int = 0) = Pitch(this, octave, accidental)

/** 화음을 이을 때 지키는 규칙. [example] 은 그 규칙대로 이은 화음들이고, 화음마다 낮은 음부터 담는다. */
enum class ChordConnection(vararg example: List<Pitch>) {
    FUNCTIONAL_HARMONY(
        listOf(C(3), C(4), E(4), G(4)),
        listOf(A(3), C(4), E(4), A(4)),
        listOf(F(3), C(4), F(4), A(4)),
        listOf(G(3), B(3), D(4), G(4)),
        listOf(C(3), C(4), E(4), G(4)),
    ),
    CHROMATIC_MEDIANT(
        listOf(C(3), C(4), E(4), G(4)),
        listOf(A(3, FLAT), C(4), E(4, FLAT), A(4, FLAT)),
        listOf(E(3), B(3), E(4), G(4, SHARP)),
        listOf(C(3), C(4), E(4), G(4)),
    ),
    NEO_RIEMANNIAN(
        listOf(C(4), E(4), G(4)),
        listOf(C(4), E(4, FLAT), G(4)),
        listOf(C(4), E(4, FLAT), A(4, FLAT)),
        listOf(C(4), F(4), A(4, FLAT)),
        listOf(C(4), F(4), A(4)),
    ),
    PLANING(
        listOf(C(4), F(4), B(4, FLAT)),
        listOf(D(4), G(4), C(5)),
        listOf(F(4), B(4, FLAT), E(5, FLAT)),
        listOf(E(4, FLAT), A(4, FLAT), D(5, FLAT)),
        listOf(C(4), F(4), B(4, FLAT)),
    ),
    VOICE_LEADING(
        listOf(E(4, FLAT), E(4), F(4), G(4, FLAT)),
        listOf(D(4), E(4), F(4), A(4, FLAT)),
        listOf(C(4), E(4), G(4), C(5)),
    ),
    TWELVE_TONE(
        listOf(C(4), E(4), G(4)),
        listOf(D(4), F(4), A(4)),
        listOf(C(4, SHARP), F(4, SHARP), A(4, SHARP)),
        listOf(D(4, SHARP), G(4, SHARP), B(4)),
    ),
    ;

    val example: List<List<Pitch>> = example.toList()
}
