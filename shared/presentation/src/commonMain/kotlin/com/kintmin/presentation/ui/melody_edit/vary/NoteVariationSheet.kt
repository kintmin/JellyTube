package com.kintmin.presentation.ui.melody_edit.vary

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.NoteVariation
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.presentation.component.core.keepScrollInsideSheet
import com.kintmin.presentation.ui.chord_studio.sample.ChordSampleRow

/** 음표를 통째로 바꾸는 법을 하나씩 들어 보고 고른다. */
@Composable
internal fun NoteVariationSheet(
    title: String,
    variations: List<NoteVariation>,
    sounding: NoteVariation?,
    onClick: (NoteVariation) -> Unit,
    onChoose: (NoteVariation) -> Unit,
    onDismiss: () -> Unit,
) {
    JellyTubeBottomSheet(onDismissRequest = onDismiss) {
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin),
            text = title,
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(bottom = 8.dp),
            text = "누르면 곡과 함께 들려줍니다.",
            style = MaterialTheme.typography.bodySmall,
            color = JellyTubeTheme.colors.contentMuted,
        )
        NoteVariationList(
            modifier = Modifier.weight(1f, fill = false).keepScrollInsideSheet(),
            variations = variations,
            sounding = sounding,
            onClick = onClick,
            onChoose = onChoose,
        )
    }
}

@Composable
private fun NoteVariationList(
    variations: List<NoteVariation>,
    sounding: NoteVariation?,
    onClick: (NoteVariation) -> Unit,
    onChoose: (NoteVariation) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        items(items = variations, key = { it }) { variation ->
            ChordSampleRow(
                name = variation.text.name,
                term = variation.text.term,
                detail = variation.text.reason,
                isSounding = variation == sounding,
                onClick = { onClick(variation) },
                actionText = "바꾸기",
                onClickAction = { onChoose(variation) },
            )
        }
    }
}

@Preview
@Composable
private fun NoteVariationListPreview() {
    JellyTubeTheme {
        NoteVariationList(variations = NoteVariation.entries, sounding = NoteVariation.RETROGRADE, onClick = {}, onChoose = {})
    }
}
