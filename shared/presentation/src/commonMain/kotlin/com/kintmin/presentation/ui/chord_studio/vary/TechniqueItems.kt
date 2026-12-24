package com.kintmin.presentation.ui.chord_studio.vary

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.presentation.ui.chord_studio.ChordStudioIntent
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState
import com.kintmin.presentation.ui.chord_studio.sample.ChordSampleRow
import com.kintmin.presentation.ui.chord_studio.sample.SamplesHeader
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.descriptionOf
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.offBarMarkOf
import com.kintmin.presentation.ui.chord_studio.text.styleReasons
import com.kintmin.presentation.ui.chord_studio.text.text
import com.kintmin.presentation.ui.chord_studio.text.title

internal fun LazyListScope.techniqueItems(
    progression: ChordProgression,
    data: ChordStudioUiState,
    hasOptionsAbove: Boolean,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    data.techniqueSections().forEachIndexed { index, section ->
        item(key = section.title) {
            SamplesHeader(
                title = section.title,
                description = section.description,
                showDivider = hasOptionsAbove || index > 0,
            )
        }
        items(items = section.techniques, key = { "${section.title} $it" }) { technique ->
            val sample = ChordSample.Varied(progression, data.variation + technique)
            ChordSampleRow(
                name = technique.text.name,
                term = technique.text.term,
                detail = technique.styleReasons[data.style] ?: technique.text.reason,
                isSounding = data.sounding?.sample == sample,
                onClick = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
                actionText = if (technique in data.variation.techniques) "빼기" else "고르기",
                onClickAction = { sendIntent(ChordStudioIntent.OnToggleTechnique(technique)) },
                mark = (technique as? ChordPattern)?.let { data.placement?.offBarMarkOf(it) },
            )
        }
    }
}

private class TechniqueSection(val title: String, val description: String?, val techniques: List<ChordTechnique>)

private fun ChordStudioUiState.techniqueSections(): List<TechniqueSection> {
    if (style == null) {
        return techniques.groupBy { it.group }.map { (group, members) -> TechniqueSection(group.title, group.description, members) }
    }
    val (favorites, others) = techniques.partition { style in it.styles }
    return listOf(
        TechniqueSection("${style.label} 변주", favoritesDescription(style, hasFavorites = favorites.isNotEmpty()), favorites),
        TechniqueSection("그 밖의 변주", description = null, others),
    ).filter { it.description != null || it.techniques.isNotEmpty() }
}

private fun favoritesDescription(style: ChordStyle, hasFavorites: Boolean): String =
    if (hasFavorites) style.descriptionOf("변주") else "이 종류에는 ${style.label}에서 즐겨 쓴 변주가 없습니다."
