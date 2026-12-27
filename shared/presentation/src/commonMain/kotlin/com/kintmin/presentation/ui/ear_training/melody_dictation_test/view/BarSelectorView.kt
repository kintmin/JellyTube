package com.kintmin.presentation.ui.ear_training.melody_dictation_test.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BAR
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.STEPS
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.SoundingBadge
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestUiState

/** 마디를 고르는 버튼에 그 마디에 찍은 멜로디를 작게 그려, 보이지 않는 마디도 잊지 않게 한다. */
@Composable
internal fun BarSelectorView(
    data: MelodyDictationTestUiState,
    isVertical: Boolean,
    onSelectBar: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttons = @Composable { buttonModifier: Modifier ->
        repeat(data.question.barCount) { bar ->
            val grade = if (data.phase != Phase.GRADED) "" else if (data.isBarCorrect(bar)) " 정답" else " 오답"
            BarButton(
                modifier = buttonModifier,
                text = "${bar + 1}마디$grade",
                notes = data.chosen.filterKeys { it / CELLS_PER_BAR == bar }.mapKeys { it.key % CELLS_PER_BAR },
                isSelected = data.bar == bar,
                isSounding = data.soundingCells?.let { it.first / CELLS_PER_BAR == bar } == true,
                enabled = data.phase != Phase.READY,
                onClick = { onSelectBar(bar) },
            )
        }
    }
    if (isVertical) {
        Column(modifier = modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            buttons(Modifier.fillMaxWidth())
        }
    } else {
        Row(modifier = modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            buttons(Modifier.weight(1f))
        }
    }
}

@Composable
private fun BarButton(
    text: String,
    notes: Map<Int, Int>,
    isSelected: Boolean,
    isSounding: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.heightIn(min = 48.dp).semantics { role = Role.Tab },
        selected = isSelected,
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        color = if (isSelected) colorScheme.surfaceContainerHighest else colorScheme.surface,
        border = if (isSelected) BorderStroke(2.dp, colorScheme.tertiary) else BorderStroke(1.dp, colorScheme.outline),
    ) {
        if (isSounding) Box(contentAlignment = Alignment.TopEnd) { SoundingBadge(Modifier.padding(6.dp)) }
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            NotesOverview(modifier = Modifier.fillMaxWidth().height(24.dp), notes = notes, color = colorScheme.tertiary)
        }
    }
}

@Composable
private fun NotesOverview(notes: Map<Int, Int>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cellSize = Size(size.width / CELLS_PER_BAR, size.height / STEPS.count())
        notes.forEach { (cell, step) ->
            drawRoundRect(
                color = color,
                topLeft = Offset(cell * cellSize.width, (STEPS.last - step) * cellSize.height),
                size = Size(cellSize.width - 1.dp.toPx(), cellSize.height),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
        }
    }
}

@Preview
@Composable
private fun BarSelectorViewPreview() {
    JellyTubeTheme {
        BarSelectorView(
            data = MelodyDictationTestUiState.of(EarTestLevel.ADVANCED).copy(phase = Phase.ANSWERING, chosen = mapOf(0 to 0, 3 to 4, 9 to 6)),
            isVertical = false,
            onSelectBar = {},
        )
    }
}
