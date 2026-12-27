package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.text.barLabel

/** 이은 화음으로 다음에 할 일. 멜로디를 처음 고르는 동안에는 목록에서 고르는 것이 다음 일이라 없다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChordActionBar(data: ChordStudioUiState, sendIntent: (ChordStudioIntent) -> Unit) {
    val varied = data.varied ?: return
    if (data.stage == Stage.CHOOSING_TUNE && varied.tune == null) return
    val placement = data.placement
    val made = data.made ?: return
    val next = when {
        data.stage == Stage.CHOOSING || data.stage == Stage.CHOOSING_TUNE || data.stage == Stage.ARRANGING -> null
        // 화음과 멜로디를 다 갖췄으면 남은 일은 한 곡으로 펼치는 것뿐이다. 변주하고 다듬는 것은 위의 줄로 간다.
        varied.tune != null -> "곡으로 펼치기" to Stage.ARRANGING
        data.stage == Stage.LINKING -> "변주하기" to Stage.VARYING
        data.canAddTune -> "멜로디 얹기" to Stage.CHOOSING_TUNE
        else -> null
    }
    var isShowDiscardDialog by remember { mutableStateOf(false) }
    JellyTubeConfirmDialog(
        showDialog = isShowDiscardDialog,
        title = "만들던 곡 버리기",
        message = "지금까지 고른 화음과 멜로디가 사라지고 되돌릴 수 없습니다.",
        confirmText = "버리기",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = { sendIntent(ChordStudioIntent.OnDiscardSong) },
        onDismiss = { isShowDiscardDialog = false },
    )
    BottomActionBar {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 글자가 다 들어갈 너비로 줄을 나눠야 큰 글자에서 잘리지 않고 버튼째 줄을 넘긴다.
            val buttonModifier = Modifier.weight(1f).width(IntrinsicSize.Max)
            when {
                data.stage == Stage.CHOOSING -> {
                    if (placement == null) {
                        SecondaryActionButton(
                            text = "버리기",
                            contentColor = JellyTubeTheme.colors.destructiveContent,
                            onClick = { isShowDiscardDialog = true },
                        )
                    }
                    BottomActionButton(
                        modifier = buttonModifier,
                        text = if (placement == null) "만들던 곡 이어서 하기" else "잇던 화음으로 돌아가기",
                        // 붙일 자리가 바뀌었으면 보던 단계가 거기서는 없을 수 있다.
                        onClick = { sendIntent(ChordStudioIntent.OnChangeStage(if (placement == null) data.leftStage else Stage.LINKING)) },
                    )
                }

                data.stage == Stage.CHOOSING_TUNE -> BottomActionButton(
                    modifier = buttonModifier,
                    text = "고른 멜로디로 돌아가기",
                    onClick = { sendIntent(ChordStudioIntent.OnChangeStage(Stage.EDITING_TUNE)) },
                )

                placement == null && next != null -> {
                    val (text, stage) = next
                    BottomActionButton(
                        modifier = buttonModifier,
                        text = text,
                        onClick = { sendIntent(ChordStudioIntent.OnChangeStage(stage)) },
                    )
                }

                placement == null -> BottomActionButton(
                    modifier = buttonModifier,
                    text = "곡으로 저장",
                    onClick = { sendIntent(ChordStudioIntent.OnClickSave(made)) },
                )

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
private fun SecondaryActionButton(text: String, onClick: () -> Unit, contentColor: Color = MaterialTheme.colorScheme.onSurface) {
    OutlinedButton(
        modifier = Modifier.height(BottomActionBarDefaults.buttonHeight),
        shape = BottomActionBarDefaults.buttonShape,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface, contentColor = contentColor),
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
