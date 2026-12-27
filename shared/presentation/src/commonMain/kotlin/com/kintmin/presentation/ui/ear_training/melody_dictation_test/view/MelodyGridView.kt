package com.kintmin.presentation.ui.ear_training.melody_dictation_test.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.color.DISABLED_CONTENT_ALPHA
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.BEATS_PER_BAR
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BAR
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BEAT
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.STEPS
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.soundingOutline
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestIntent
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestUiState
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.solfegeOf

/** 글자와 함께 커지지 않으면 솔♯이 솔로 잘려 보인다. */
private val ROW_LABEL_WIDTH = 28.dp
private val GRID_MAX_HEIGHT = 384.dp
private val SIDE_SELECTOR_WIDTH = 104.dp

/** 박과 박 사이. 박이 한눈에 묶여 보이게 칸 사이보다 넓다. */
private val BEAT_GAP = 6.dp

/** 가로는 박자, 세로는 계이름인 한 마디의 격자. 마디가 여럿이면 위에서 고른다. */
@Composable
internal fun MelodyGridView(
    data: MelodyDictationTestUiState,
    sendIntent: (MelodyDictationTestIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var held by remember(data.question, data.bar, data.phase) { mutableStateOf<HeldNote?>(null) }
    val paneModifier = modifier.alpha(if (data.phase == Phase.READY) DISABLED_CONTENT_ALPHA else 1f)
    val barSelector = @Composable { selectorModifier: Modifier, isVertical: Boolean ->
        if (data.question.barCount > 1) {
            BarSelectorView(
                modifier = selectorModifier,
                data = data,
                isVertical = isVertical,
                onSelectBar = { sendIntent(MelodyDictationTestIntent.OnSelectBar(it)) },
            )
        }
    }
    val grid = @Composable { gridModifier: Modifier ->
        Row(modifier = gridModifier.heightIn(max = GRID_MAX_HEIGHT)) {
            RowLabels(
                modifier = Modifier.width(ROW_LABEL_WIDTH * LocalDensity.current.fontScale).fillMaxHeight(),
                tonality = data.question.tonality,
                heldStep = held?.step,
                isTonicSounding = data.sounding?.step == EarTestStep.Tonic,
            )
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(BEAT_GAP)) {
                repeat(BEATS_PER_BAR) { beat ->
                    BeatView(
                        modifier = Modifier.weight(1f),
                        data = data,
                        firstCell = data.bar * CELLS_PER_BAR + beat * CELLS_PER_BEAT,
                        beatLabel = "${beat + 1}박",
                        held = held,
                        onHold = { held = it },
                        sendIntent = sendIntent,
                    )
                }
            }
        }
    }
    // 낮은 창에서 위에 두면 줄이 글자보다 낮아진다.
    if (isLandscapeWindow()) {
        Row(modifier = paneModifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            barSelector(Modifier.width(SIDE_SELECTOR_WIDTH), true)
            grid(Modifier.weight(1f))
        }
    } else {
        Column(modifier = paneModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            barSelector(Modifier.fillMaxWidth(), false)
            grid(Modifier.weight(1f, fill = false))
        }
    }
}

@Composable
private fun BeatView(
    data: MelodyDictationTestUiState,
    firstCell: Int,
    beatLabel: String,
    held: HeldNote?,
    onHold: (HeldNote?) -> Unit,
    sendIntent: (MelodyDictationTestIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val soundingCells = data.soundingCells
    val isBeatSounding = soundingCells == firstCell until firstCell + CELLS_PER_BEAT
    Column(modifier = modifier) {
        Row(modifier = Modifier.weight(1f).soundingOutline(isBeatSounding)) {
            repeat(CELLS_PER_BEAT) { index ->
                val cell = firstCell + index
                MelodyCellColumnView(
                    modifier = Modifier.weight(1f).fillMaxHeight().soundingOutline(!isBeatSounding && soundingCells?.contains(cell) == true),
                    data = data,
                    cell = cell,
                    heldStep = held?.takeIf { it.cell == cell }?.step,
                    onHold = { step -> onHold(step?.let { HeldNote(cell, it) }) },
                    sendIntent = sendIntent,
                )
            }
        }
        GridLabel(text = beatLabel)
    }
}

@Composable
private fun RowLabels(tonality: Tonality, heldStep: Int?, isTonicSounding: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier.clearAndSetSemantics {}) {
        STEPS.reversed().forEach { step ->
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                val isTonic = step == STEPS.first || step == STEPS.last
                val isHeld = step == heldStep
                val isSounding = isTonicSounding && step == STEPS.first
                Text(
                    modifier = if (isSounding) {
                        Modifier.background(MaterialTheme.colorScheme.onSurface, MaterialTheme.shapes.extraSmall).padding(horizontal = 4.dp)
                    } else {
                        Modifier
                    },
                    text = tonality.solfegeOf(step),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isTonic || isHeld) FontWeight.Bold else null,
                    color = when {
                        isSounding -> MaterialTheme.colorScheme.surface
                        isHeld -> MaterialTheme.colorScheme.tertiary
                        isTonic -> MaterialTheme.colorScheme.onSurface
                        else -> JellyTubeTheme.colors.contentSubtle
                    },
                    maxLines = 1,
                )
            }
        }
        // 박 이름이 차지한 높이를 비워 줄을 칸과 맞춘다.
        GridLabel(text = "")
    }
}

@Composable
private fun GridLabel(text: String) {
    Text(
        modifier = Modifier.clearAndSetSemantics {},
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = JellyTubeTheme.colors.contentSubtle,
        maxLines = 1,
    )
}

/** 누르고 있는 손가락이 가리키는 음. 손을 떼기 전에는 답이 아니다. */
internal data class HeldNote(val cell: Int, val step: Int)

@Preview
@Composable
private fun MelodyGridViewPreview() {
    JellyTubeTheme {
        MelodyGridView(
            modifier = Modifier.fillMaxWidth(),
            data = MelodyDictationTestUiState.of(EarTestLevel.ADVANCED).copy(phase = Phase.ANSWERING, chosen = mapOf(0 to 0, 3 to 4)),
            sendIntent = {},
        )
    }
}
