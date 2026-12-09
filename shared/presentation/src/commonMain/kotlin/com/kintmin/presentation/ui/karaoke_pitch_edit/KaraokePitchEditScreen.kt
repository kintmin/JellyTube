package com.kintmin.presentation.ui.karaoke_pitch_edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.presentation.animation.rememberExtrapolatedPositionMs
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.theme.JellyTubeButtonColors
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.topAppBarCompactHeight
import com.kintmin.presentation.theme.topAppBarHeight
import com.kintmin.presentation.ui.common.DetailTopAppBar
import com.kintmin.presentation.ui.common.isCompactWindowHeight
import com.kintmin.presentation.ui.custom_ui.timeline.TimelineEdgeAutoScroller
import com.kintmin.presentation.ui.custom_ui.timeline.TimelineViewportState
import com.kintmin.presentation.ui.custom_ui.timeline.rememberTimelineEdgeAutoScroller
import com.kintmin.presentation.ui.custom_ui.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchControlsView
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchTimeLabel
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchRollView
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchSidePanelWidth
import com.kintmin.presentation.ui.karaoke_pitch.view.PitchRollAxis
import com.kintmin.presentation.ui.karaoke_pitch.view.SelectionRect
import com.kintmin.presentation.ui.karaoke_pitch_edit.dialog.KaraokePitchEditExitDialog
import com.kintmin.presentation.ui.karaoke_pitch_edit.view.KaraokePitchEditNoteRow
import com.kintmin.presentation.ui.karaoke_pitch_edit.view.KaraokePitchEditShiftRow
import com.kintmin.presentation.ui.karaoke_pitch_edit.view.karaokePitchEditRollGestures
import org.koin.compose.viewmodel.koinViewModel

/** 음표 하나를 고치려면 보기 화면보다 좁게 봐야 손가락으로 끝을 잡을 수 있다. */
private const val INITIAL_VISIBLE_MS = 5_000L

@Composable
fun KaraokePitchEditScreen(
    navigateToBack: () -> Unit,
) {
    val viewModel = koinViewModel<KaraokePitchEditViewModel>()
    val data by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is KaraokePitchEditEvent.ShowToast -> toaster.show(event.message)
                KaraokePitchEditEvent.NavigateToBack -> navigateToBack()
            }
        }
    }

    KaraokePitchEditScreen(
        navigateToBack = navigateToBack,
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun KaraokePitchEditScreen(
    navigateToBack: () -> Unit,
    data: KaraokePitchEditUiState,
    sendIntent: (KaraokePitchEditIntent) -> Unit,
) {
    var isShowExitDialog by remember { mutableStateOf(false) }
    val isCompactHeight = isCompactWindowHeight()

    // 저장 중에 나가면 저장이 끝났는지 알 수 없다. 끝날 때까지 뒤로가기를 삼킨다.
    val onBackPressed = {
        when {
            data.isSaving -> Unit
            data.isDirty -> isShowExitDialog = true
            else -> navigateToBack()
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = data.isDirty || data.isSaving,
    ) {
        if (!data.isSaving) isShowExitDialog = true
    }

    KaraokePitchEditExitDialog(
        isShow = isShowExitDialog,
        onDismiss = { isShowExitDialog = false },
        onConfirmExit = navigateToBack,
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = "음표 편집",
                onClickBack = onBackPressed,
                expandedHeight = if (isCompactHeight) topAppBarCompactHeight else topAppBarHeight,
                actions = { EditActions(data = data, sendIntent = sendIntent) },
            )
        },
    ) { innerPadding ->
        if (data.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val viewport = rememberTimelineViewportState(initialVisibleMs = INITIAL_VISIBLE_MS, maxVisibleRatio = 1f)
        val autoScroller = rememberTimelineEdgeAutoScroller(viewport)
        val positionMs = rememberExtrapolatedPositionMs(data.positionMs, data.isPlaying)
        SideEffect { viewport.updateContent(data.durationMs) }
        LaunchedEffect(data.isPlaying) {
            if (data.isPlaying) viewport.resumeFollow()
        }
        LaunchedEffect(data.positionMs) {
            viewport.follow(data.positionMs)
        }

        val roll: @Composable (Modifier) -> Unit = { modifier ->
            Box(modifier = modifier) {
                KaraokePitchRollView(
                    modifier = Modifier.fillMaxSize(),
                    viewport = viewport,
                    notes = data.notes,
                    positionMs = positionMs,
                    gestures = rememberEditGestures(viewport, autoScroller, data, sendIntent),
                    selectedIndices = data.selectedIndices,
                    grabbedEdge = data.grabbedEdge,
                    selectionBox = data.selectionBox,
                    isRangeFrozen = data.isGrabbing || data.selectionBox != null,
                    isRangeSticky = true,
                )
                KaraokePitchTimeLabel(
                    modifier = Modifier.align(Alignment.TopEnd),
                    positionMs = data.positionMs,
                    durationMs = data.durationMs,
                )
            }
        }
        val tools: @Composable () -> Unit = {
            KaraokePitchEditNoteRow(
                modifier = Modifier,
                selectedNote = data.selectedNote,
                selectedCount = data.selectedIndices.size,
                canStepUp = data.sheet.canTranspose(data.selectedIndices, 1),
                canStepDown = data.sheet.canTranspose(data.selectedIndices, -1),
                canInsert = data.canInsertAtPlayhead,
                onClickStepPitch = { sendIntent(KaraokePitchEditIntent.OnClickStepPitch(it)) },
                onClickDelete = { sendIntent(KaraokePitchEditIntent.OnClickDelete) },
                onClickInsert = { sendIntent(KaraokePitchEditIntent.OnClickInsert) },
            )
            KaraokePitchEditShiftRow(
                modifier = Modifier,
                shiftedMs = data.shiftedMs,
                enabled = data.notes.isNotEmpty() && !data.isSaving,
                onShift = { sendIntent(KaraokePitchEditIntent.OnClickShift(it)) },
                isNarrow = isCompactHeight,
            )
            KaraokePitchControlsView(
                modifier = Modifier,
                isPlaying = data.isPlaying,
                guideVolume = data.guideVolume,
                originalVolume = data.originalVolume,
                onClickPlayPause = { sendIntent(KaraokePitchEditIntent.OnClickPlayPause) },
                onChangeGuideVolume = { sendIntent(KaraokePitchEditIntent.OnChangeGuideVolume(it)) },
                onChangeOriginalVolume = { sendIntent(KaraokePitchEditIntent.OnChangeOriginalVolume(it)) },
            )
        }

        // 낮은 창에서 아래에 쌓으면 음표 화면이 행 하나 5dp 남짓으로 눌려 고를 수 없다. 도구를 오른쪽 기둥으로 세운다.
        if (isCompactHeight) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                roll(Modifier.weight(1f).fillMaxHeight())
                Column(
                    modifier = Modifier
                        .width(KaraokePitchSidePanelWidth)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    tools()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                roll(Modifier.weight(1f))
                tools()
            }
        }
    }
}

/** 제스처는 처음 한 번 붙으므로, 음표와 선택은 최신 값을 읽는 람다로 넘긴다. */
@Composable
private fun rememberEditGestures(
    viewport: TimelineViewportState,
    autoScroller: TimelineEdgeAutoScroller,
    data: KaraokePitchEditUiState,
    sendIntent: (KaraokePitchEditIntent) -> Unit,
): suspend PointerInputScope.(axis: () -> PitchRollAxis) -> Unit {
    val currentData by rememberUpdatedState(data)
    val haptic = LocalHapticFeedback.current
    return remember(viewport, autoScroller, sendIntent) {
        { axis ->
            karaokePitchEditRollGestures(
                viewport = viewport,
                autoScroller = autoScroller,
                axis = axis,
                notes = { currentData.notes },
                selectedIndex = { currentData.selectedIndex },
                onTapNote = { sendIntent(KaraokePitchEditIntent.OnTapNote(it)) },
                onTapEmpty = { sendIntent(KaraokePitchEditIntent.OnTapEmpty(it)) },
                onLongPressed = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                onLongPressEmpty = { ms, midi -> sendIntent(KaraokePitchEditIntent.OnLongPressEmpty(ms, midi)) },
                onDragSelectionBox = { fromMs, toMs, fromMidi, toMidi ->
                    sendIntent(
                        KaraokePitchEditIntent.OnDragSelectionBox(SelectionRect(fromMs, toMs, fromMidi, toMidi)),
                    )
                },
                onSelectionBoxEnded = { sendIntent(KaraokePitchEditIntent.OnSelectionBoxEnded) },
                onGrabStarted = { sendIntent(KaraokePitchEditIntent.OnGrabStarted(it)) },
                onDragEdge = { index, edge, ms -> sendIntent(KaraokePitchEditIntent.OnDragEdge(index, edge, ms)) },
                onDragPitch = { index, midi -> sendIntent(KaraokePitchEditIntent.OnDragPitch(index, midi)) },
                onGrabEnded = { sendIntent(KaraokePitchEditIntent.OnGrabEnded) },
            )
        }
    }
}

@Composable
private fun EditActions(
    data: KaraokePitchEditUiState,
    sendIntent: (KaraokePitchEditIntent) -> Unit,
) {
    IconButton(
        onClick = { sendIntent(KaraokePitchEditIntent.OnClickUndo) },
        enabled = data.canUndo && !data.isSaving,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Undo,
            contentDescription = "되돌리기",
        )
    }
    IconButton(
        onClick = { sendIntent(KaraokePitchEditIntent.OnClickRedo) },
        enabled = data.canRedo && !data.isSaving,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Redo,
            contentDescription = "다시하기",
        )
    }
    TextButton(
        onClick = { sendIntent(KaraokePitchEditIntent.OnClickSave) },
        enabled = data.isDirty && !data.isSaving,
        colors = JellyTubeButtonColors.text(),
    ) {
        Text(text = if (data.isSaving) "저장 중" else "저장")
    }
}

@Preview
@Composable
private fun KaraokePitchEditScreenPreview() {
    JellyTubeTheme {
        KaraokePitchEditScreen(
            navigateToBack = {},
            data = KaraokePitchEditUiState.getMock(),
            sendIntent = {},
        )
    }
}
