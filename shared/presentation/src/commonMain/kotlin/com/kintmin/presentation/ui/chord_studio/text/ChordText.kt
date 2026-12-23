package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordSample

/** [detail] 은 화음이면 흔히 쓰인 곳, 잇는 방법이면 이은 화음들이다. */
internal data class ChordText(val name: String, val term: String, val detail: String, val reason: String)

internal val ChordSample.text: ChordText
    get() = when (this) {
        is ChordSample.Single -> kind.text
        is ChordSample.Connected -> connection.text
    }
