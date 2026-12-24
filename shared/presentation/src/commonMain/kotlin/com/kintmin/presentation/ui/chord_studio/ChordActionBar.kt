package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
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
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionBarDefaults
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.text.barLabel

/** 이은 화음으로 다음에 할 일. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChordActionBar(data: ChordStudioUiState, sendIntent: (ChordStudioIntent) -> Unit) {
    val varied = data.varied ?: return
    val placement = data.placement
    val shown = if (data.stage == Stage.LINKING) ChordSample.Linked(varied.progression) else varied
    val send = { sendIntent(ChordStudioIntent.OnClickSend(shown)) }
    val startVarying = { sendIntent(ChordStudioIntent.OnChangeStage(Stage.VARYING)) }
    BottomActionBar {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 글자가 다 들어갈 너비로 줄을 나눠야 큰 글자에서 잘리지 않고 버튼째 줄을 넘긴다.
            val buttonModifier = Modifier.weight(1f).width(IntrinsicSize.Max)
            when {
                data.stage == Stage.CHOOSING -> BottomActionButton(
                    modifier = buttonModifier,
                    text = "잇던 화음으로 돌아가기",
                    onClick = { sendIntent(ChordStudioIntent.OnChangeStage(Stage.LINKING)) },
                )

                placement == null && data.stage == Stage.LINKING -> {
                    SecondaryActionButton(text = SEND_TEXT, onClick = send)
                    BottomActionButton(modifier = buttonModifier, text = "변주하기", onClick = startVarying)
                }

                placement == null -> BottomActionButton(modifier = buttonModifier, text = SEND_TEXT, onClick = send)

                else -> {
                    if (data.stage == Stage.LINKING) {
                        SecondaryActionButton(text = "변주하기", onClick = startVarying)
                    }
                    BottomActionButton(
                        modifier = buttonModifier,
                        text = "${placement.barLabel}에 붙이기",
                        onClick = { sendIntent(ChordStudioIntent.OnClickPaste(shown)) },
                    )
                }
            }
        }
    }
}

private const val SEND_TEXT = "멜로디 만들기로 보내기"

/** 목록 위에 떠 있어 바탕이 비치지 않아야 한다. */
@Composable
private fun SecondaryActionButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        modifier = Modifier.height(BottomActionBarDefaults.buttonHeight),
        shape = BottomActionBarDefaults.buttonShape,
        colors = JellyTubeButtonColors.secondary().copy(containerColor = MaterialTheme.colorScheme.surface),
        elevation = BottomActionBarDefaults.buttonElevation(),
        onClick = onClick,
    ) {
        Text(text = text, maxLines = 1)
    }
}

@Preview
@Composable
private fun ChordActionBarPreview() {
    JellyTubeTheme {
        ChordActionBar(
            data = ChordStudioUiState(stage = Stage.LINKING, progression = ChordProgression(ChordKind.MAJOR)),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ChordActionBarPlacementPreview() {
    val score = MelodyScore()
    JellyTubeTheme {
        ChordActionBar(
            data = ChordStudioUiState(
                placement = ChordPlacement(score, layerIndex = null, startTick = 2 * score.ticksPerBar),
                stage = Stage.LINKING,
                progression = ChordProgression(ChordKind.MAJOR),
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun SecondaryActionButtonPreview() {
    JellyTubeTheme { SecondaryActionButton(text = "변주하기", onClick = {}) }
}
