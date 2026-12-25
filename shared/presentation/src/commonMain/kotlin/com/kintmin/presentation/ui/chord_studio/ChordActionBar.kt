package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionBarDefaults
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.text.barLabel

/** 이은 화음으로 다음에 할 일. 멜로디를 처음 고르는 동안에는 목록에서 고르는 것이 다음 일이라 없다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChordActionBar(data: ChordStudioUiState, sendIntent: (ChordStudioIntent) -> Unit) {
    val varied = data.varied ?: return
    if (data.stage == Stage.CHOOSING_TUNE && varied.tune == null) return
    val placement = data.placement
    val sample = if (data.stage == Stage.ARRANGING) data.arranged ?: return else varied
    val send = { sendIntent(ChordStudioIntent.OnClickSend(sample)) }
    val next = when (data.stage) {
        Stage.LINKING -> "변주하기" to Stage.VARYING
        Stage.VARYING -> when {
            !data.canAddTune -> null
            varied.tune == null -> "멜로디 얹기" to Stage.CHOOSING_TUNE
            else -> "멜로디 다듬기" to Stage.EDITING_TUNE
        }
        Stage.EDITING_TUNE -> "곡으로 펼치기" to Stage.ARRANGING
        Stage.CHOOSING, Stage.CHOOSING_TUNE, Stage.ARRANGING -> null
    }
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

                data.stage == Stage.CHOOSING_TUNE -> BottomActionButton(
                    modifier = buttonModifier,
                    text = "고른 멜로디로 돌아가기",
                    onClick = { sendIntent(ChordStudioIntent.OnChangeStage(Stage.EDITING_TUNE)) },
                )

                placement == null && next != null -> {
                    val (text, stage) = next
                    SecondaryActionButton(text = SEND_TEXT, onClick = send)
                    BottomActionButton(
                        modifier = buttonModifier,
                        text = text,
                        onClick = { sendIntent(ChordStudioIntent.OnChangeStage(stage)) },
                    )
                }

                placement == null -> BottomActionButton(modifier = buttonModifier, text = SEND_TEXT, onClick = send)

                else -> {
                    next?.let { (text, stage) ->
                        SecondaryActionButton(text = text, onClick = { sendIntent(ChordStudioIntent.OnChangeStage(stage)) })
                    }
                    BottomActionButton(
                        modifier = buttonModifier,
                        text = if (data.isReopened) "곡에 반영하기" else "${placement.barLabel}에 붙이기",
                        enabled = sample != placement.section?.song,
                        onClick = { sendIntent(ChordStudioIntent.OnClickPaste(sample)) },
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
        // 좁은 휴대폰에서도 주 버튼과 한 줄에 선다.
        contentPadding = PaddingValues(horizontal = 16.dp),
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
