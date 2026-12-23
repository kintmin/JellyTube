package com.kintmin.presentation.ui.chord_studio.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.rule.styles
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.presentation.component.core.keepScrollInsideSheet
import com.kintmin.presentation.ui.chord_studio.ListenButton
import com.kintmin.presentation.ui.chord_studio.text.label
import com.kintmin.presentation.ui.chord_studio.text.styleReasons
import com.kintmin.presentation.ui.chord_studio.text.text
import com.kintmin.presentation.ui.chord_studio.text.title

/** 겹쳐 둔 변주 하나의 설명. 듣기는 겹친 것을 모두 들려준다. */
@Composable
internal fun TechniqueDetailSheet(
    technique: ChordTechnique,
    isSounding: Boolean,
    onClickPlay: () -> Unit,
    onClickRemove: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    JellyTubeBottomSheet(onDismissRequest = onDismissRequest) {
        TechniqueDetailView(
            modifier = Modifier.weight(1f, fill = false).keepScrollInsideSheet().verticalScroll(rememberScrollState()),
            technique = technique,
            isSounding = isSounding,
            onClickPlay = onClickPlay,
        )
        OutlinedButton(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp).height(48.dp),
            onClick = onClickRemove,
            colors = JellyTubeButtonColors.text(),
        ) {
            Text("이 변주 빼기")
        }
    }
}

@Composable
internal fun TechniqueDetailView(
    technique: ChordTechnique,
    isSounding: Boolean,
    onClickPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = technique.text
    Column(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = text.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = text.term,
                    style = MaterialTheme.typography.bodyMedium,
                    color = JellyTubeTheme.colors.contentMuted,
                )
            }
            ListenButton(isSounding = isSounding, onClick = onClickPlay)
        }
        Text(text = text.reason, style = MaterialTheme.typography.bodyMedium)
        ChordFact(label = "종류", value = technique.group.title)
        technique.styles.forEach { (style, evidence) ->
            ChordFact(label = style.label, value = technique.styleReasons.getValue(style), evidence = evidence)
        }
        if (technique.styles.isNotEmpty()) EvidenceFact(technique.styles.values.toList())
    }
}

@Preview
@Composable
private fun TechniqueDetailViewPreview() {
    JellyTubeTheme {
        TechniqueDetailView(technique = ChordPattern.SWING, isSounding = false, onClickPlay = {})
    }
}
