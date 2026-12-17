package com.kintmin.presentation.ui.listening_mode.texts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import com.kintmin.domain.listening_mode.model.ListeningModeLayout
import com.kintmin.domain.listening_mode.model.ListeningModePanel
import com.kintmin.domain.listening_mode.model.ListeningModeText
import com.kintmin.domain.listening_mode.rule.ListeningModePlacement
import com.kintmin.domain.listening_mode.rule.ListeningModeTexts
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.listening_mode.edit.ListeningModeEditablePanel
import com.kintmin.presentation.ui.listening_mode.panels.ListeningModePanelMover
import com.kintmin.presentation.ui.listening_mode.panels.rememberListeningModePanelMover
import com.kintmin.presentation.ui.listening_mode.sized_text.ListeningModeSizedTextView

@Composable
fun ListeningModeTextsView(
    layout: ListeningModeLayout,
    screen: IntSize,
    isEditing: Boolean,
    mover: ListeningModePanelMover,
    onChangeLayout: (ListeningModeLayout) -> Unit,
    onGestureEnd: () -> Unit,
    onClickText: (id: Long) -> Unit,
) {
    val heights = remember { mutableStateMapOf<Long, Int>() }
    var resizeStart by remember { mutableStateOf<ListeningModePanel?>(null) }
    val min = ListeningModePlacement.TEXT_MIN_WIDTH
    val max = ListeningModePlacement.TEXT_MAX_WIDTH

    Box(modifier = Modifier.fillMaxSize()) {
        layout.texts.forEach { text ->
            val height = heights[text.id] ?: 0
            val panel = ListeningModePlacement.clampPanel(text.panel, mover.heightFraction(height), min, max)
            fun place(moved: ListeningModePanel) =
                onChangeLayout(layout.copy(texts = ListeningModeTexts.move(layout.texts, text.id, moved)))
            ListeningModeEditablePanel(
                panel = panel,
                screen = screen,
                isEditing = isEditing,
                label = "글씨",
                onMove = { dx, dy -> place(mover.move(panel, dx, dy, height, min, max)) },
                onResizeStart = { resizeStart = panel },
                onResize = { totalDx, _ -> place(mover.resize(resizeStart ?: panel, totalDx, height, min, max)) },
                onGestureEnd = onGestureEnd,
                onHeightChanged = { heights[text.id] = it },
                onClick = { onClickText(text.id) },
            ) {
                ListeningModeSizedTextView(text = text.content)
            }
        }
    }
}

@Preview
@Composable
private fun ListeningModeTextsViewPreview() {
    JellyTubeTheme {
        ListeningModeTextsView(
            layout = ListeningModeLayout.DEFAULT.copy(
                texts = listOf(ListeningModeText(1, "비 오는 밤", ListeningModePanel(0.3f, 0.4f, 0.3f))),
            ),
            screen = IntSize(844, 390),
            isEditing = true,
            mover = rememberListeningModePanelMover(IntSize(844, 390)),
            onChangeLayout = {},
            onGestureEnd = {},
            onClickText = {},
        )
    }
}
