package com.kintmin.presentation.ui.melody_edit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.layout.isCompactWindowHeight
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.device.AppPermission
import com.kintmin.presentation.platform.device.isDeviceAudioLibrarySupported
import com.kintmin.presentation.platform.device.rememberPermissionController
import com.kintmin.presentation.platform.picker.rememberAudioFilePicker
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.chord_studio.ChordPasteScreen
import com.kintmin.presentation.ui.melody_edit.dialog.MelodySaveDialog
import com.kintmin.presentation.ui.melody_edit.dialog.MelodyTempoDialog
import com.kintmin.presentation.ui.melody_edit.song_picker.MelodySongPickerSheet
import com.kintmin.presentation.ui.melody_edit.vary.NoteVariationSheet
import com.kintmin.presentation.ui.melody_edit.view.MelodyAddChordsButton
import com.kintmin.presentation.ui.melody_edit.view.MelodyAudioHint
import com.kintmin.presentation.ui.melody_edit.view.MelodyAudioToolRow
import com.kintmin.presentation.ui.melody_edit.view.MelodyNoteSelectHint
import com.kintmin.presentation.ui.melody_edit.view.MelodyNoteToolRow
import com.kintmin.presentation.ui.melody_edit.view.MelodyTimelineView
import com.kintmin.presentation.ui.melody_edit.view.MelodyTransportBar
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MelodyEditScreen(
    navigateToBack: () -> Unit,
) {
    val viewModel = koinViewModel<MelodyEditViewModel>()
    val data by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    val permissionController = rememberPermissionController()
    val audioFilePicker = rememberAudioFilePicker(startAtAudioRoot = true) { viewModel.sendIntent(MelodyEditIntent.OnPickAudioFiles(it)) }

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is MelodyEditEvent.ShowToast -> toaster.show(event.message)
                // 권한이 있으면 원본의 위치만 남긴다. 거절해도 복사해서 쓸 수 있으므로 막지 않는다.
                MelodyEditEvent.LaunchAudioFilePicker ->
                    if (isDeviceAudioLibrarySupported && !permissionController.isGranted(AppPermission.DeviceAudio)) {
                        permissionController.request(listOf(AppPermission.DeviceAudio)) { audioFilePicker.launch() }
                    } else {
                        audioFilePicker.launch()
                    }

                MelodyEditEvent.NavigateToBack -> navigateToBack()
            }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(MelodyEditIntent.OnStop) }

    Box {
        val chordPlacement = data.chordPlacement
        // 화음을 고르는 동안에도 남겨 두어야 돌아왔을 때 보던 자리와 확대가 그대로다. 화면 낭독기에는 덮인 것을 읽히지 않는다.
        Box(modifier = if (chordPlacement == null) Modifier else Modifier.clearAndSetSemantics {}) {
            MelodyEditScreen(
                navigateToBack = navigateToBack,
                data = data,
                sendIntent = viewModel::sendIntent,
            )
        }
        if (chordPlacement != null) {
            ChordPasteScreen(
                placement = chordPlacement,
                link = data.clickedLink,
                pcmOf = viewModel::pcmOf,
                onPaste = { viewModel.sendIntent(MelodyEditIntent.OnPasteChords(it)) },
                onClose = { viewModel.sendIntent(MelodyEditIntent.OnDismissChords) },
            )
        }
    }
    if (data.isSongPickerShown) {
        MelodySongPickerSheet(
            onSelect = { viewModel.sendIntent(MelodyEditIntent.OnSelectSong(it)) },
            onDismiss = { viewModel.sendIntent(MelodyEditIntent.OnDismissSongPicker) },
        )
    }
}

@Composable
fun MelodyEditScreen(
    navigateToBack: () -> Unit,
    data: MelodyEditUiState,
    sendIntent: (MelodyEditIntent) -> Unit,
) {
    var isShowTempoDialog by remember { mutableStateOf(false) }
    var isShowSaveDialog by remember { mutableStateOf(false) }
    val isCompactHeight = isCompactWindowHeight()
    // 낮은 창에서는 음표 칸을 넓게 두려고 도구를 한 줄에 모은다. 좁기까지 하면 한 줄에 들어가지 않는다.
    val hasSingleToolRow = isCompactHeight && isLandscapeWindow()
    val openedLayer = data.openedLayerIndex?.let(data.score.layers::getOrNull)

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = openedLayer != null,
    ) {
        sendIntent(MelodyEditIntent.OnCloseLayer)
    }

    MelodyTempoDialog(
        isShow = isShowTempoDialog,
        bpm = data.score.bpm,
        beatsPerBar = data.score.beatsPerBar,
        onDismiss = { isShowTempoDialog = false },
        onConfirm = { bpm, beatsPerBar ->
            isShowTempoDialog = false
            sendIntent(MelodyEditIntent.OnChangeTempo(bpm, beatsPerBar))
        },
    )
    MelodySaveDialog(
        isShow = isShowSaveDialog,
        defaultName = data.name,
        hasOriginalSong = data.hasOriginalSong,
        hasAudioEdit = data.hasAudioEdit,
        onDismiss = { isShowSaveDialog = false },
        onConfirm = {
            isShowSaveDialog = false
            sendIntent(MelodyEditIntent.OnConfirmSave(it))
        },
    )

    data.varying?.let { varying ->
        val isWholeLayer = varying.indices.size == (data.score.layers[varying.layerIndex] as MelodyNoteLayer).notes.size
        NoteVariationSheet(
            title = if (isWholeLayer) "${data.titleOf(varying.layerIndex)} 전체 변주" else "음표 ${varying.indices.size}개 변주",
            variations = varying.options.keys.toList(),
            sounding = varying.sounding,
            onClick = { sendIntent(MelodyEditIntent.OnClickVariation(it)) },
            onChoose = { sendIntent(MelodyEditIntent.OnChooseVariation(it)) },
            onDismiss = { sendIntent(MelodyEditIntent.OnDismissVariations) },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = data.openedLayerIndex?.takeIf { openedLayer != null }?.let(data::titleOf) ?: data.name,
                overline = if (openedLayer != null) data.name else null,
                onClickBack = { if (openedLayer != null) sendIntent(MelodyEditIntent.OnCloseLayer) else navigateToBack() },
                expandedHeight = if (isCompactHeight) JellyTubeTopAppBarDefaults.compactHeight else JellyTubeTopAppBarDefaults.height,
                actions = {
                    EditActions(data = data, hasAddChords = hasSingleToolRow, onClickSave = {
                    if (data.saveBlocker == null) isShowSaveDialog = true else sendIntent(MelodyEditIntent.OnClickBlockedSave)
                    }, sendIntent = sendIntent)
                },
            )
        },
    ) { innerPadding ->
        if (data.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = JellyTubeProgressIndicatorDefaults.color)
            }
            return@Scaffold
        }
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            MelodyTimelineView(modifier = Modifier.weight(1f), data = data, sendIntent = sendIntent)
            if (hasSingleToolRow) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MelodyTransportBar(
                        data = data,
                        hasAddChords = false,
                        onClickTempo = { isShowTempoDialog = true },
                        sendIntent = sendIntent,
                    )
                    LayerToolRow(modifier = Modifier.weight(1f), data = data, sendIntent = sendIntent)
                }
            } else {
                LayerToolRow(data = data, sendIntent = sendIntent)
                if (data.openedLayer != null) MelodyNoteSelectHint() else if (data.hasAudioLayer) MelodyAudioHint(data)
                MelodyTransportBar(data = data, hasAddChords = true, onClickTempo = { isShowTempoDialog = true }, sendIntent = sendIntent)
            }
        }
    }
}

@Composable
private fun LayerToolRow(data: MelodyEditUiState, sendIntent: (MelodyEditIntent) -> Unit, modifier: Modifier = Modifier) {
    when {
        data.openedLayer != null -> MelodyNoteToolRow(modifier = modifier, data = data, sendIntent = sendIntent)
        // 고를 때마다 나타났다 사라지면 화면이 밀리므로 음원 레이어가 있으면 늘 둔다
        data.hasAudioLayer -> MelodyAudioToolRow(modifier = modifier, data = data, sendIntent = sendIntent)
    }
}

@Composable
private fun EditActions(
    data: MelodyEditUiState,
    hasAddChords: Boolean,
    onClickSave: () -> Unit,
    sendIntent: (MelodyEditIntent) -> Unit,
) {
    IconButton(onClick = { sendIntent(MelodyEditIntent.OnClickUndo) }, enabled = data.canUndo) {
        Icon(imageVector = Icons.AutoMirrored.Rounded.Undo, contentDescription = "되돌리기")
    }
    IconButton(onClick = { sendIntent(MelodyEditIntent.OnClickRedo) }, enabled = data.canRedo) {
        Icon(imageVector = Icons.AutoMirrored.Rounded.Redo, contentDescription = "다시하기")
    }
    if (hasAddChords) MelodyAddChordsButton(data = data, sendIntent = sendIntent)
    TextButton(onClick = onClickSave, enabled = data.canSave, colors = JellyTubeButtonColors.text()) {
        Text(if (data.isSaving) "저장 중" else "곡으로 저장")
    }
}

@Preview
@Composable
private fun MelodyEditScreenLayerListPreview() {
    JellyTubeTheme {
        MelodyEditScreen(navigateToBack = {}, data = MelodyEditUiState.getMock(), sendIntent = {})
    }
}

@Preview
@Composable
private fun MelodyEditScreenRollPreview() {
    JellyTubeTheme {
        MelodyEditScreen(
            navigateToBack = {},
            data = MelodyEditUiState.getMock().copy(openedLayerIndex = 0, selectedNoteIndices = setOf(1)),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun MelodyEditScreenAudioPreview() {
    JellyTubeTheme {
        MelodyEditScreen(
            navigateToBack = {},
            data = MelodyEditUiState.getMock().copy(selectedAudioLayerIndex = 2, selectedClipIndex = 0),
            sendIntent = {},
        )
    }
}
