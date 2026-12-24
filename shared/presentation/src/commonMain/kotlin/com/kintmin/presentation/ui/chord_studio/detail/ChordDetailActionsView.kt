package com.kintmin.presentation.ui.chord_studio.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.ui.chord_studio.text.barLabel

/** 화음 하나로 할 수 있는 일. 할 수 없는 것은 null 이다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChordDetailActionsView(
    onClickStart: (() -> Unit)?,
    onClickReplace: (() -> Unit)?,
    placement: ChordPlacement?,
    onClickPaste: () -> Unit,
) {
    if (onClickStart == null && onClickReplace == null && placement == null) return
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 글자가 다 들어갈 너비로 줄을 나눠야 큰 글자에서 잘리지 않고 버튼째 줄을 넘긴다.
        val buttonModifier = Modifier.weight(1f).width(IntrinsicSize.Max).height(48.dp)
        val startText = @Composable { Text(text = "이 화음으로 시작하기", maxLines = 1) }
        when {
            onClickStart == null -> Unit
            placement == null -> Button(modifier = buttonModifier, onClick = onClickStart) { startText() }
            else -> OutlinedButton(
                modifier = Modifier.height(48.dp),
                colors = JellyTubeButtonColors.secondary(),
                onClick = onClickStart,
            ) { startText() }
        }
        if (onClickReplace != null) {
            Button(modifier = buttonModifier, onClick = onClickReplace) { Text(text = "이 화음 바꾸기", maxLines = 1) }
        }
        if (placement != null) {
            Button(modifier = buttonModifier, onClick = onClickPaste) { Text(text = "${placement.barLabel}에 붙이기", maxLines = 1) }
        }
    }
}

@Preview
@Composable
private fun ChordDetailActionsViewPreview() {
    JellyTubeTheme {
        ChordDetailActionsView(
            onClickStart = {},
            onClickReplace = null,
            placement = ChordPlacement(MelodyScore(), layerIndex = null, startTick = 0),
            onClickPaste = {},
        )
    }
}
