package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.extension.symbol

/** 옆으로 밀지 않고도 모두 보이게 펼쳐 둔 칩. */
@Composable
internal fun OptionSection(title: String, chips: @Composable () -> Unit) {
    SectionHeader(text = title)
    FlowRow(
        modifier = Modifier.padding(horizontal = screenHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips()
    }
}

@Preview
@Composable
private fun OptionSectionPreview() {
    JellyTubeTheme {
        Column {
            OptionSection(title = "근음") {
                OptionChips(options = PitchName.COMMON, selected = PitchName.COMMON.first(), labelOf = { it.symbol }, onSelect = {})
            }
        }
    }
}
