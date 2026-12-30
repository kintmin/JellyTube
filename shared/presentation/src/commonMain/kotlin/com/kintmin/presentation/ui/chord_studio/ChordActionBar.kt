package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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

/** 만든 것을 남기거나 다음 단계로 간다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChordActionBar(data: ChordStudioUiState, sendIntent: (ChordStudioIntent) -> Unit) {
    val made = data.made ?: return
    val placement = data.placement
    val hasTune = data.varied?.tune != null
    // 아직 고르지 않았으면 목록에서 고르는 것이 다음 일이다.
    val isChoosingFirstTune = data.stage == Stage.CHOOSING_TUNE && !hasTune
    val next = when {
        data.stage == Stage.ARRANGING || isChoosingFirstTune -> null
        data.stage == Stage.CHOOSING_TUNE -> "고른 멜로디로 돌아가기" to Stage.EDITING_TUNE
        // 화음과 멜로디를 다 갖췄으면 남은 일은 한 곡으로 펼치는 것뿐이다. 변주하고 다듬는 것은 위의 줄로 간다.
        hasTune -> "곡으로 펼치기" to Stage.ARRANGING
        data.stage == Stage.LINKING -> "변주하기" to Stage.VARYING
        data.canAddTune -> "멜로디 얹기" to Stage.CHOOSING_TUNE
        else -> null
    }
    BottomActionBar {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 글자가 다 들어갈 너비로 줄을 나눠야 큰 글자에서 잘리지 않고 버튼째 줄을 넘긴다.
            val buttonModifier = Modifier.weight(1f).width(IntrinsicSize.Max)
            when {
                placement == null -> {
                    val save = { sendIntent(ChordStudioIntent.OnClickSave(made)) }
                    if (next != null) {
                        val (text, stage) = next
                        SecondaryActionButton(text = "저장", onClick = save)
                        BottomActionButton(
                            modifier = buttonModifier,
                            text = text,
                            onClick = { sendIntent(ChordStudioIntent.OnChangeStage(stage)) },
                        )
                    } else if (isChoosingFirstTune) {
                        // 방금 들어 본 멜로디까지 저장되는 줄 알기 쉽다.
                        SecondaryActionButton(modifier = buttonModifier, text = "멜로디 없이 저장", onClick = save)
                    } else {
                        BottomActionButton(modifier = buttonModifier, text = "저장", onClick = save)
                    }
                }

                else -> {
                    next?.let { (text, stage) ->
                        SecondaryActionButton(text = text, onClick = { sendIntent(ChordStudioIntent.OnChangeStage(stage)) })
                    }
                    BottomActionButton(
                        modifier = buttonModifier,
                        text = if (data.isReopened) "곡에 반영하기" else "${placement.barLabel}에 붙이기",
                        enabled = made != placement.section?.song,
                        onClick = { sendIntent(ChordStudioIntent.OnClickPaste(made)) },
                    )
                }
            }
        }
    }
}

/** 목록 위에 떠 있어 바탕이 비치지 않아야 한다. */
@Composable
private fun SecondaryActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        modifier = modifier.height(BottomActionBarDefaults.buttonHeight).widthIn(min = 96.dp),
        shape = BottomActionBarDefaults.buttonShape,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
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
private fun ChordActionBarChoosingTunePreview() {
    JellyTubeTheme {
        ChordActionBar(
            data = ChordStudioUiState(stage = Stage.CHOOSING_TUNE, progression = ChordProgression(ChordKind.MAJOR)),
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
