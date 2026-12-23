package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle

internal data class ChordText(val name: String, val term: String, val reason: String)

internal val ChordSample.text: ChordText
    get() = when (this) {
        is ChordSample.Single -> kind.text
        is ChordSample.Connected -> connection.text
    }

/** 용어 뒤에 화음 기호를 붙인다. */
internal fun ChordSample.termIn(style: ChordStyle?): String = when (this) {
    is ChordSample.Single -> listOfNotNull(kind.termIn(style), kind.symbolFrom(chords.first().first())).joinToString()
    is ChordSample.Connected -> connection.text.term
}
