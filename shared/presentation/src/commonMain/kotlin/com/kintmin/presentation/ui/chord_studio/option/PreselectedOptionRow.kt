package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.presentation.component.core.OptionChip
import com.kintmin.presentation.component.core.TitledRow
import com.kintmin.presentation.ui.chord_studio.animateScrollToShow
import com.kintmin.presentation.ui.chord_studio.text.label

/**
 * 앱이 먼저 골라 두는 줄. 고른 칩이 줄 밖에 있으면 아무것도 고르지 않은 듯 보여, 보이는 데까지 밀어 둔다. [selected] 는 고른 것에서
 * 벗어났으면 null 이다.
 */
@Composable
internal fun <T> PreselectedOptionRow(
    title: String,
    options: List<T>,
    selected: T?,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selected) { if (selected != null) listState.animateScrollToShow(options.indexOf(selected)) }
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
}

@Preview
@Composable
private fun PreselectedOptionRowPreview() {
    JellyTubeTheme {
        PreselectedOptionRow(
            title = "빠르기",
            options = ChordTempo.entries,
            selected = ChordTempo.VERY_FAST,
            labelOf = { it.label },
            onSelect = {},
        )
    }
}
