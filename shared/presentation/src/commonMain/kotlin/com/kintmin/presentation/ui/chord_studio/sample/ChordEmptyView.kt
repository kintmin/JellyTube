package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.ui.chord_studio.text.chordsLabel
import com.kintmin.presentation.ui.chord_studio.text.emptyCombinationOf
import com.kintmin.presentation.ui.chord_studio.text.label

/** 느낌과 시대, 장르에 모두 맞는 화음이 없을 때. */
@Composable
internal fun ChordEmptyView(
    feeling: ChordFeeling,
    style: ChordStyle,
    onSelectStyle: (ChordStyle?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val combination = emptyCombinationOf(feeling, style)
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyStateView(
            modifier = Modifier.padding(bottom = 16.dp),
            icon = Icons.Rounded.MusicOff,
            title = "${chordsLabel(feeling, style)}은 없습니다",
            description = combination?.reason,
        )
        combination?.elsewhere?.let { elsewhere ->
            Button(onClick = { onSelectStyle(elsewhere) }) { Text("${elsewhere.label}에서 듣기") }
        }
        TextButton(onClick = { onSelectStyle(null) }, colors = JellyTubeButtonColors.text()) {
            Text(if (style is ChordEra) "시대 가리지 않기" else "장르 가리지 않기")
        }
    }
}

@Preview
@Composable
private fun ChordEmptyViewPreview() {
    JellyTubeTheme {
        ChordEmptyView(feeling = ChordFeeling.SCARY, style = ChordEra.IMPRESSIONIST, onSelectStyle = {})
    }
}
