package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.presentation.extension.ChordText

internal val ChordTechnique.text: ChordText
    get() = when (this) {
        is ChordVoicing -> text
        is ChordBassLine -> text
        is ChordPattern -> text
        is ScaleChange -> scale.text
        is ChordSubstitution -> text
    }
