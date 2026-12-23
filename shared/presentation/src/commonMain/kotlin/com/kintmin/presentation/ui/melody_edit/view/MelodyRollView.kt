package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.ChartLabelStyle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.presentation.gesture.timeline.TimelineEdgeAutoScroller
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.rememberTimelineEdgeAutoScroller
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState

internal val ROLL_KEY_WIDTH = 56.dp
private val MIN_ROW_HEIGHT = 32.dp

@Composable
internal fun rememberMelodyRollRowsState(layerIndex: Int, layer: MelodyNoteLayer): MelodyRollRowsState {
    val minRowHeightPx = with(LocalDensity.current) { MIN_ROW_HEIGHT.toPx() }
    return remember(layerIndex, layer.instrument) {
        MelodyRollRowsState(melodyRollRows(layer.instrument), minRowHeightPx, initialMidiOf(layer))
    }
}

/** 왼쪽 건반과 음표를 찍는 칸. 드럼이면 건반 자리에 드럼 이름이 온다. */
@Composable
internal fun MelodyRollView(
    data: MelodyEditUiState,
    layer: MelodyNoteLayer,
    rowsState: MelodyRollRowsState,
    viewport: TimelineViewportState,
    autoScroller: TimelineEdgeAutoScroller,
    positionMs: State<Long>,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        RollKeys(
            modifier = Modifier.width(ROLL_KEY_WIDTH).fillMaxHeight(),
            rowsState = rowsState,
            onPressKey = { sendIntent(MelodyEditIntent.OnPressKey(it)) },
            onReleaseKey = { sendIntent(MelodyEditIntent.OnReleaseKey) },
        )
        RollCanvas(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            data = data,
            layer = layer,
            rowsState = rowsState,
            viewport = viewport,
            autoScroller = autoScroller,
            positionMs = positionMs,
            sendIntent = sendIntent,
        )
    }
}

@Composable
private fun RollKeys(
    rowsState: MelodyRollRowsState,
    onPressKey: (midi: Int) -> Unit,
    onReleaseKey: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = ChartLabelStyle.copy(color = MaterialTheme.colorScheme.onSurface)
    val currentOnPressKey by rememberUpdatedState(onPressKey)
    val currentOnReleaseKey by rememberUpdatedState(onReleaseKey)
    Canvas(
        modifier = modifier
            .clipToBounds()
            .pointerInput(rowsState) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var midi = rowsState.midiAt(down.position.y)
                    currentOnPressKey(midi)
                    // 누른 채 화면이 닫혀도 소리가 남지 않게 한다
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) break
                            val movedMidi = rowsState.rows[rowsState.visibleRowAt(change.position.y)].midi
                            if (movedMidi != midi) {
                                midi = movedMidi
                                currentOnPressKey(midi)
                            }
                            change.consume()
                        }
                    } finally {
                        currentOnReleaseKey()
                    }
                }
            },
    ) {
        rowsState.rows.forEachIndexed { index, row ->
            val top = rowsState.topOf(index)
            if (top > size.height || top + rowsState.rowHeightPx < 0) return@forEachIndexed
            if (row.isShaded) drawRect(colors.selectedFill, Offset(0f, top), Size(size.width, rowsState.rowHeightPx))
            drawLine(colors.outlineSubtle, Offset(0f, top), Offset(size.width, top), 1.dp.toPx())
            if (row.label != null) {
                val label = textMeasurer.measure(row.label, labelStyle)
                drawText(label, topLeft = Offset(8.dp.toPx(), top + (rowsState.rowHeightPx - label.size.height) / 2))
            }
        }
    }
}

@Composable
private fun RollCanvas(
    data: MelodyEditUiState,
    layer: MelodyNoteLayer,
    rowsState: MelodyRollRowsState,
    viewport: TimelineViewportState,
    autoScroller: TimelineEdgeAutoScroller,
    positionMs: State<Long>,
    sendIntent: (MelodyEditIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    // 제스처는 처음 한 번 붙으므로 최신 값을 읽는 람다로 넘긴다.
    val currentData by rememberUpdatedState(data)
    val currentLayer by rememberUpdatedState(layer)
    val haptic = LocalHapticFeedback.current
    val ghostLayers = data.ghostLayers
    Canvas(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { rowsState.updateHeight(it.height.toFloat()) }
            .pointerInput(viewport, rowsState, autoScroller, haptic, sendIntent) {
                melodyRollGestures(
                    viewport = viewport,
                    rowsState = rowsState,
                    autoScroller = autoScroller,
                    score = { currentData.score },
                    notes = { currentLayer.notes },
                    gridTick = { currentData.grid.tick },
                    selectedIndices = { currentData.selectedNoteIndices },
                    resizableIndex = { currentData.resizableNoteIndex },
                    onPressNote = { sendIntent(MelodyEditIntent.OnPressNote(it)) },
                    onReleaseNote = { sendIntent(MelodyEditIntent.OnReleaseNote) },
                    onTapNote = { sendIntent(MelodyEditIntent.OnTapNote(it)) },
                    onTapEmpty = { tick, midi -> sendIntent(MelodyEditIntent.OnTapEmpty(tick, midi)) },
                    onDragNote = { index, deltaTick, deltaRow -> sendIntent(MelodyEditIntent.OnDragNote(index, deltaTick, deltaRow)) },
                    onDragNoteEnd = { index, deltaTick -> sendIntent(MelodyEditIntent.OnDragNoteEnd(index, deltaTick)) },
                    onGrabEnded = { sendIntent(MelodyEditIntent.OnGrabEnded) },
                    onSelectionBoxStarted = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                    onDragSelectionBox = { sendIntent(MelodyEditIntent.OnDragSelectionBox(it)) },
                    onSelectionBoxEnded = { sendIntent(MelodyEditIntent.OnSelectionBoxEnded) },
                )
            },
    ) {
        val rowHeight = rowsState.rowHeightPx
        rowsState.rows.forEachIndexed { index, row ->
            val top = rowsState.topOf(index)
            if (top > size.height || top + rowHeight < 0) return@forEachIndexed
            if (row.isShaded) drawRect(colors.subtleFill, Offset(0f, top), Size(size.width, rowHeight))
        }
        drawGridLines(viewport, data.score, data.grid.tick, colors)
        drawGhostNotes(ghostLayers, viewport, rowsState, data.score, colors)

        val now = positionMs.value
        val inset = 2.dp.toPx()
        layer.notes.forEachIndexed { index, note ->
            val left = viewport.xOf(data.score.msOf(note.startTick))
            val right = viewport.xOf(data.score.msOf(note.endTick))
            if (right < 0 || left > size.width) return@forEachIndexed
            val topLeft = Offset(left, rowsState.topOf(rowsState.rowOf(note.midi)) + inset)
            // 붙은 음표가 한 덩어리로 보이지 않게 뒤를 조금 비운다
            val barSize = Size((right - left - 1.dp.toPx()).coerceAtLeast(2f), rowHeight - inset * 2)
            val corner = CornerRadius(4.dp.toPx())
            val isSounding = data.isPlaying && now in data.score.msOf(note.startTick) until data.score.msOf(note.endTick)
            drawRoundRect(if (isSounding) colors.accentLight else colors.accentDeep, topLeft, barSize, corner)
            if (index in data.selectedNoteIndices) {
                drawRoundRect(colors.accentContent, topLeft, barSize, corner, style = Stroke(3.dp.toPx()))
            }
            if (index == data.resizableNoteIndex) {
                val handleSize = Size(6.dp.toPx(), rowHeight + inset * 4)
                drawRoundRect(
                    color = colors.accentContent,
                    topLeft = Offset(left + barSize.width - handleSize.width / 2, topLeft.y - inset * 3),
                    size = handleSize,
                    cornerRadius = CornerRadius(handleSize.width / 2),
                )
            }
        }
        data.selectionBox?.let { drawSelectionBox(it, viewport, rowsState, data.score, colors) }
        drawPlayhead(viewport, now, colors)
    }
}

@Preview
@Composable
private fun MelodyRollViewPreview() {
    JellyTubeTheme {
        val data = MelodyEditUiState.getMock().copy(openedLayerIndex = 0, selectedNoteIndices = setOf(2))
        val layer = data.openedLayer ?: return@JellyTubeTheme
        val viewport = rememberTimelineViewportState(initialVisibleMs = 4_000, maxVisibleRatio = 1f)
            .apply { updateContent(data.timelineMs); updateWidth(800f) }
        MelodyRollView(
            modifier = Modifier.height(400.dp),
            data = data,
            layer = layer,
            rowsState = rememberMelodyRollRowsState(0, layer),
            viewport = viewport,
            autoScroller = rememberTimelineEdgeAutoScroller(viewport),
            positionMs = remember { mutableLongStateOf(1_200) },
            sendIntent = {},
        )
    }
}
