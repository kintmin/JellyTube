package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordTechniqueReasonTextTest {

    @Test
    fun `변주에 붙인 시대와 장르마다 이유가 있다`() {
        val techniques = ChordVoicing.entries + ChordPattern.entries + Scale.entries.map(::ScaleChange) + ChordSubstitution.entries

        techniques.forEach { assertEquals("$it", it.styles.keys, it.styleReasons.keys) }
    }
}
