package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.presentation.ui.chord_studio.text.text

/** 고른 것이 무엇인지 아래에 풀어 적는 줄. */
@Composable
internal fun <T> DescribedOptionRow(
    title: String,
    options: List<T>,
    selected: T?,
    labelOf: (T) -> String,
    description: String,
    onSelect: (T) -> Unit,
) {
    PreselectedOptionRow(title = title, options = options, selected = selected, labelOf = labelOf, onSelect = onSelect)
    OptionDescription(description)
}

/** 고르면 무엇이 바뀌는지. */
@Composable
internal fun OptionDescription(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier.padding(horizontal = screenHorizontalMargin).padding(bottom = 4.dp),
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = JellyTubeTheme.colors.contentMuted,
    )
}

@Preview
@Composable
private fun DescribedOptionRowPreview() {
    JellyTubeTheme {
        Column {
            DescribedOptionRow(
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
