package com.kintmin.presentation.ui.chord_studio.vary

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.sample.SamplesHeader
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.offBarMarkOf
import com.kintmin.presentation.ui.chord_studio.text.text
import com.kintmin.presentation.ui.chord_studio.text.title

internal fun LazyListScope.techniqueItems(
    varied: ChordSample.Varied,
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    data.techniques.groupBy { it.group }.entries.forEachIndexed { index, (group, techniques) ->
        item(key = group.name) {
            SamplesHeader(
                title = group.title,
                description = group.description,
                showDivider = hasOptionsAbove || index > 0,
            )
        }
        items(items = techniques, key = { "$it" }) { technique ->
            TechniqueRow(
                technique = technique,
                isChosen = technique in varied.variation.techniques,
                detail = technique.text.reason,
                mark = (technique as? ChordPattern)?.let { data.placement?.offBarMarkOf(it) },
                onToggle = { sendIntent(ChordStudioIntent.OnToggleTechnique(technique)) },
            )
        }
    }
}
