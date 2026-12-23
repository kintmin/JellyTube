package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.presentation.animation.rememberExtrapolatedPositionMs
import com.kintmin.presentation.component.audio_timeline.baselineSnapTargetsMs
import com.kintmin.presentation.gesture.timeline.rememberTimelineEdgeAutoScroller
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState

/** 기본 빠르기로 두 마디. 16분음표 칸도 손가락으로 누를 수 있다. */
private const val INITIAL_VISIBLE_MS = 4_000L

/** 마디 눈금과 그 아래의 레이어 목록 또는 음표 칸. 둘을 오가도 보던 자리와 확대는 그대로다. */
@Composable
internal fun MelodyTimelineView(data: MelodyEditUiState, sendIntent: (MelodyEditIntent) -> Unit, modifier: Modifier = Modifier) {
    val viewport = rememberTimelineViewportState(initialVisibleMs = INITIAL_VISIBLE_MS, maxVisibleRatio = 1f)
    val autoScroller = rememberTimelineEdgeAutoScroller(viewport)
    val layerScrollState = rememberScrollState()
    val positionMs = rememberExtrapolatedPositionMs(data.positionMs, data.isPlaying)
    SideEffect { viewport.updateContent(data.timelineMs) }
    LaunchedEffect(data.isPlaying) {
        if (data.isPlaying) viewport.resumeFollow()
    }
    LaunchedEffect(data.positionMs) { viewport.follow(data.positionMs) }
    val openedLayer = data.openedLayer
    val rowsState = openedLayer?.let { rememberMelodyRollRowsState(data.openedLayerIndex ?: 0, it) }
    LaunchedEffect(data.addedTicks) {
        val ticks = data.addedTicks ?: return@LaunchedEffect
        viewport.reveal(data.score.msOf(ticks.first), data.score.msOf(ticks.last))
        rowsState?.reveal(data.selectedNoteIndices.map { openedLayer.notes[it].midi })
        sendIntent(MelodyEditIntent.OnAddedNotesShown)
    }

    val beatsMs = remember(data.score.bpm, data.timelineMs) {
        (0..data.score.tickAt(data.timelineMs) step MelodyNote.TICKS_PER_BEAT).map(data.score::msOf)
    }
    val selectedTimeline = data.selectedAudioLayer?.timeline
    val snapTargetsMs = remember(selectedTimeline, beatsMs) { selectedTimeline?.let { it.baselineSnapTargetsMs() + beatsMs }.orEmpty() }
    Column(modifier = modifier) {
        MelodyRulerView(
            modifier = Modifier.padding(start = if (openedLayer != null) ROLL_KEY_WIDTH else LAYER_HEADER_WIDTH),
            viewport = viewport,
            score = data.score,
            positionMs = positionMs,
            snapTargetsMs = snapTargetsMs,
            onSeek = { sendIntent(MelodyEditIntent.OnSeek(it)) },
            onSeekEnded = { sendIntent(MelodyEditIntent.OnSeekEnded) },
        )
        if (openedLayer != null && rowsState != null) {
            MelodyRollView(
                modifier = Modifier.weight(1f),
                data = data,
                layer = openedLayer,
                rowsState = rowsState,
                viewport = viewport,
                autoScroller = autoScroller,
                positionMs = positionMs,
                sendIntent = sendIntent,
            )
        } else {
            MelodyLayerListView(
                modifier = Modifier.weight(1f),
                data = data,
                beatsMs = beatsMs,
                viewport = viewport,
                autoScroller = autoScroller,
                scrollState = layerScrollState,
                positionMs = positionMs,
                sendIntent = sendIntent,
            )
        }
    }
}

@Preview
@Composable
private fun MelodyTimelineViewPreview() {
    JellyTubeTheme {
        MelodyTimelineView(data = MelodyEditUiState.getMock(), sendIntent = {})
    }
}
