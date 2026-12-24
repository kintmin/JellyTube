package com.kintmin.presentation.ui.ear_training.bass_line_test

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.extension.label
import com.kintmin.presentation.ui.ear_training.bass_line_test.BassLineTestUiState.AnswerSlot

private val SLOT_MIN_HEIGHT = 56.dp
private val SLOTS_MAX_WIDTH = 400.dp

/** 건반을 누른 차례대로 차는 답. 채점하면 틀린 칸에 정답을 함께 보인다. */
@Composable
internal fun AnswerSlotsView(slots: List<AnswerSlot>, onClickSlot: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.widthIn(max = SLOTS_MAX_WIDTH).fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        slots.forEachIndexed { index, slot ->
            AnswerSlotView(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                order = index + 1,
                slot = slot,
                onClick = { onClickSlot(index) },
            )
        }
    }
}

@Composable
private fun AnswerSlotView(order: Int, slot: AnswerSlot, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val isGraded = slot.answer != null
    val isHit = isGraded && slot.key == slot.answer
    val border = when {
        isHit || slot.isNext -> BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
        isGraded -> BorderStroke(2.dp, JellyTubeTheme.colors.destructiveContent)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }
    Surface(
        modifier = modifier.semantics {
            contentDescription = listOfNotNull("${order}번째 음", slot.key?.keyName).joinToString()
            // 건반이 소리를 내지 않아 들어간 음을 읽어 준다. 다음 문제로 비워질 때까지 읽으면 문제와 겹친다.
            if (slot.key != null && !isGraded) liveRegion = LiveRegionMode.Polite
            when {
                isHit -> stateDescription = "맞힘"
                slot.answer != null -> stateDescription = "틀림, 정답 ${slot.answer.keyName}"
                slot.key != null -> stateDescription = "누르면 비움"
                else -> stateDescription = "비어 있음"
            }
        },
        enabled = slot.key != null && !isGraded,
        shape = MaterialTheme.shapes.small,
        color = if (slot.key == null) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = border,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.heightIn(min = SLOT_MIN_HEIGHT).padding(vertical = 4.dp).clearAndSetSemantics {},
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (isGraded) {
                    Icon(
                        modifier = Modifier.size(18.dp),
                        imageVector = if (isHit) Icons.Rounded.Check else Icons.Rounded.Close,
                        contentDescription = null,
                        tint = if (isHit) MaterialTheme.colorScheme.tertiary else JellyTubeTheme.colors.destructiveContent,
                    )
                }
                Text(
                    text = slot.key?.keyName ?: order.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (slot.key == null) JellyTubeTheme.colors.contentMuted else MaterialTheme.colorScheme.onSurface,
                )
            }
            if (slot.answer != null && !isHit) {
                Text(
                    text = "정답 ${slot.answer.keyName}",
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private val Int.keyName: String get() = PitchName.COMMON[this].label

@Preview
@Composable
private fun AnswerSlotsViewPreview() {
    JellyTubeTheme {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AnswerSlotsView(
                slots = listOf(AnswerSlot(0), AnswerSlot(7), AnswerSlot(null, isNext = true), AnswerSlot(null)),
                onClickSlot = {},
            )
            AnswerSlotsView(
                slots = listOf(AnswerSlot(0, answer = 0), AnswerSlot(5, answer = 7), AnswerSlot(9, answer = 9), AnswerSlot(5, answer = 5)),
                onClickSlot = {},
            )
        }
    }
}
