package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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

private val SLOT_MIN_HEIGHT = 56.dp
private val SLOTS_MAX_WIDTH = 400.dp

/** [answer] 는 채점하기 전이면 null 이다. */
data class AnswerSlot<T : Any>(val choice: T?, val isNext: Boolean = false, val answer: T? = null)

/** 누른 차례대로 차는 답. [soundingSlot] 은 지금 울리는 차례다. 채점하면 틀린 칸에 정답을 함께 보인다. [spokenNameOf] 는 화면 낭독기가 읽는 이름이다. */
@Composable
internal fun <T : Any> AnswerSlotsView(
    slots: List<AnswerSlot<T>>,
    noun: String,
    nameOf: (T) -> String,
    onClickSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
    spokenNameOf: (T) -> String = nameOf,
    soundingSlot: Int? = null,
) {
    Row(
        modifier = modifier.widthIn(max = SLOTS_MAX_WIDTH).fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        slots.forEachIndexed { index, slot ->
            AnswerSlotView(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                order = index + 1,
                noun = noun,
                slot = slot,
                isSounding = index == soundingSlot,
                nameOf = nameOf,
                spokenNameOf = spokenNameOf,
                onClick = { onClickSlot(index) },
            )
        }
    }
}

@Composable
private fun <T : Any> AnswerSlotView(
    order: Int,
    noun: String,
    slot: AnswerSlot<T>,
    isSounding: Boolean,
    nameOf: (T) -> String,
    spokenNameOf: (T) -> String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isGraded = slot.answer != null
    val isHit = isGraded && slot.choice == slot.answer
    val border = when {
        isHit || slot.isNext -> BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
        isGraded -> BorderStroke(2.dp, JellyTubeTheme.colors.destructiveContent)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }
    Surface(
        modifier = modifier.semantics {
            contentDescription = listOfNotNull("${order}번째 $noun", slot.choice?.let(spokenNameOf)).joinToString()
            // 채점하기 전에는 눌러도 소리가 나지 않아 들어간 답을 읽어 준다. 다음 문제로 비워질 때까지 읽으면 문제와 겹친다.
            if (slot.choice != null && !isGraded) liveRegion = LiveRegionMode.Polite
            when {
                isHit -> stateDescription = "맞힘"
                slot.answer != null -> stateDescription = "틀림, 정답 ${spokenNameOf(slot.answer)}"
                slot.choice != null -> stateDescription = "누르면 비움"
                else -> stateDescription = "비어 있음"
            }
        },
        enabled = slot.choice != null && !isGraded,
        shape = MaterialTheme.shapes.small,
        color = if (slot.choice == null) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = border,
        onClick = onClick,
    ) {
        if (isSounding) Box(contentAlignment = Alignment.TopEnd) { SoundingBadge(Modifier.padding(4.dp)) }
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
                    text = slot.choice?.let(nameOf) ?: order.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (slot.choice == null) JellyTubeTheme.colors.contentMuted else MaterialTheme.colorScheme.onSurface,
                )
            }
            if (slot.answer != null && !isHit) {
                Text(
                    text = "정답 ${nameOf(slot.answer)}",
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Preview
@Composable
private fun AnswerSlotsViewPreview() {
    JellyTubeTheme {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AnswerSlotsView(
                slots = listOf(AnswerSlot("도"), AnswerSlot("솔"), AnswerSlot(null, isNext = true), AnswerSlot(null)),
                noun = "음",
                nameOf = { it },
                onClickSlot = {},
            )
            AnswerSlotsView(
                slots = listOf(AnswerSlot("I", answer = "I"), AnswerSlot("V", answer = "V7"), AnswerSlot("vi", answer = "vi")),
                noun = "화음",
                nameOf = { it },
                onClickSlot = {},
            )
        }
    }
}
