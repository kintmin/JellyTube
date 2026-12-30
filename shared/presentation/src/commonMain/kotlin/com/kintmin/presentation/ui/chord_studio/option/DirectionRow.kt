package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.OptionRow
import com.kintmin.presentation.ui.chord_studio.text.label

/** 지금 고르는 화음을 앞 화음보다 높일지 낮출지. */
@Composable
internal fun DirectionRow(selected: SoundDirection?, onSelect: (SoundDirection?) -> Unit) {
    OptionRow(title = "높낮이") {
        OptionChips(options = listOf(null) + SoundDirection.entries, selected = selected, labelOf = { it.label }, onSelect = onSelect)
    }
}

@Preview
@Composable
private fun DirectionRowPreview() {
    JellyTubeTheme { DirectionRow(selected = SoundDirection.UP, onSelect = {}) }
}
