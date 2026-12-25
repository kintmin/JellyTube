package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.Interval
import com.kintmin.presentation.extension.ChordText
import com.kintmin.presentation.extension.symbol
import com.kintmin.presentation.extension.symbolFrom
import com.kintmin.presentation.extension.termIn
import com.kintmin.presentation.extension.text

internal val ChordSample.Plain.text: ChordText
    get() = when (this) {
        is ChordSample.Single -> chord.kind.text
        is ChordSample.Connected -> connection.text
        is ChordSample.Linked -> progression.links.last().text
    }

/** 이름은 칩에 적어 두고 그 아래에 풀어 적는 말. */
internal val ChordText.description: String get() = "$term. $reason"

/** 앞 화음에서 넘어온 길을 말하고, 그것이 없으면 화음 자체를 말한다. */
internal val LinkedChord.text: ChordText get() = move?.text ?: chord.kind.text

/** 화음 기호를 붙인 용어. 기호가 없는 화음은 부르는 말에 이미 용어가 들어 있다. */
internal val LinkedChord.term: String get() = chord.label.let { if (it.endsWith(text.term)) it else "$it, ${text.term}" }

/** 용어에 화음 기호를 붙인다. */
internal fun ChordSample.Plain.termIn(style: ChordStyle?): String = when (this) {
    is ChordSample.Single -> listOfNotNull(chord.kind.termIn(style), chord.kind.symbolFrom(chord.root)).joinToString()
    is ChordSample.Connected -> connection.text.term
    is ChordSample.Linked -> progression.links.last().term
}

/** 시작음까지 부르는 말. 정해진 기호가 없으면 용어로 부른다. 베이스가 근음이 아니면 빗금 뒤에 적는다. */
internal val Chord.label: String
    get() = (kind.symbolFrom(root) ?: "${root.symbol}부터 ${kind.text.term}") + if (isSlash) "/${bass.symbol}" else ""

/** 근음에서 몇 번째 음인가. */
internal val Interval.degree: String get() = "${steps + 1}도"

internal val ChordProgression.symbols: String get() = chords.joinToString(" ") { it.label }
