package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.presentation.ui.chord_studio.animateScrollToShow
import com.kintmin.presentation.ui.chord_studio.text.text

/** 처음에는 앱이 골라 준 것이라, 고른 칩이 줄 밖에 있으면 아무것도 고르지 않은 듯 보인다. 보이는 데까지 밀어 둔다. */
@Composable
internal fun <T> TuneOptionRow(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    description: String,
    onSelect: (T) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selected) { listState.animateScrollToShow(options.indexOf(selected)) }
    TitledRow(title = title) {
        LazyRow(
            modifier = Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(start = 12.dp, end = screenHorizontalMargin),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(options) { OptionChip(label = labelOf(it), isSelected = it == selected, onClick = { onSelect(it) }) }
        }
    }
    OptionDescription(description)
}

/** 바로 위 줄이 무엇을 바꾸는지. */
@Composable
internal fun OptionDescription(text: String) {
    Text(
        modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(bottom = 4.dp),
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = JellyTubeTheme.colors.contentMuted,
    )
}

@Preview
@Composable
private fun TuneOptionRowPreview() {
    JellyTubeTheme {
        Column {
            TuneOptionRow(
                title = "리듬",
                options = TuneRhythm.entries,
                selected = TuneRhythm.RUN,
                labelOf = { it.text.name },
                description = TuneRhythm.RUN.text.reason,
                onSelect = {},
            )
        }
    }
}

@Preview
@Composable
private fun OptionDescriptionPreview() {
    JellyTubeTheme { OptionDescription(TuneRhythm.TALK.text.reason) }
}
