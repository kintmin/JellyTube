package com.kintmin.presentation.ui.chord_studio.vary

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.presentation.component.core.list.SelectionCheckIndicator
import com.kintmin.presentation.ui.chord_studio.sample.SampleTexts
import com.kintmin.presentation.ui.chord_studio.text.text

/** 누르면 바로 바꿔 들려주고, 다시 누르면 뺀다. 들려주기만 하면 들은 것이 고른 것인 줄 알고 다음으로 넘어간다. */
@Composable
internal fun TechniqueRow(
    technique: ChordTechnique,
    isChosen: Boolean,
    detail: String,
    mark: String?,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = isChosen, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(start = 4.dp, end = screenHorizontalMargin, top = 8.dp, bottom = 8.dp)
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 골랐는지는 줄이 이미 읽어 준다.
        SelectionCheckIndicator(modifier = Modifier.clearAndSetSemantics {}, isChecked = isChosen)
        SampleTexts(name = technique.text.name, term = technique.text.term, detail = detail, mark = mark)
    }
}

@Preview
@Composable
private fun TechniqueRowPreview() {
    JellyTubeTheme {
        Column {
            listOf(ChordVoicing.OPEN to true, ChordPattern.SWING to false).forEach { (technique, isChosen) ->
                TechniqueRow(technique = technique, isChosen = isChosen, detail = technique.text.reason, mark = null, onToggle = {})
            }
        }
    }
}
