package com.kintmin.presentation.ui.chord_studio.vary

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.musictheory.Scale
import com.kintmin.presentation.component.core.OptionRow
import com.kintmin.presentation.component.core.OptionRow
import com.kintmin.presentation.ui.chord_studio.text.text

/** 겹쳐 둔 변주. 비었을 때도 자리를 차지해야 고르는 순간 아래의 목록이 밀리지 않는다. */
@Composable
internal fun ChosenTechniquesView(techniques: List<ChordTechnique>, onClick: (ChordTechnique) -> Unit) {
    OptionRow(title = "고른 변주") {
        if (techniques.isEmpty()) {
            Box(modifier = Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                Text(
                    text = "마음에 드는 것을 고르면 겹쳐집니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JellyTubeTheme.colors.contentMuted,
                )
            }
        }
        techniques.forEach { technique ->
            AssistChip(onClick = { onClick(technique) }, label = { Text(technique.text.name) })
        }
    }
}

@Preview
@Composable
private fun ChosenTechniquesViewPreview() {
    JellyTubeTheme {
        Column {
            ChosenTechniquesView(techniques = emptyList(), onClick = {})
            ChosenTechniquesView(techniques = listOf(ScaleChange(Scale.DORIAN), ChordPattern.SWING), onClick = {})
        }
    }
}
