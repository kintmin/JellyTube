package com.kintmin.presentation.ui.chord_studio.option

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.OptionChips
import com.kintmin.presentation.component.core.OptionRow
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.LinkingUnit
import com.kintmin.presentation.ui.chord_studio.text.label

/** 맨 뒤에 화음을 한 번에 얼마나 이을지. */
@Composable
internal fun LinkingUnitRow(selected: LinkingUnit, onSelect: (LinkingUnit) -> Unit) {
    OptionRow(title = "잇기") {
        OptionChips(options = LinkingUnit.entries, selected = selected, labelOf = { it.label }, onSelect = onSelect)
    }
}

@Preview
@Composable
private fun LinkingUnitRowPreview() {
    JellyTubeTheme { LinkingUnitRow(selected = LinkingUnit.PHRASE, onSelect = {}) }
}
