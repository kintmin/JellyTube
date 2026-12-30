package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.rule.recommendTunes
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.component.dialog.EditExitDialog
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.ChoosingWay
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.StartingPoint
import com.kintmin.presentation.ui.chord_studio.save.SongSaveDialog
import com.kintmin.presentation.ui.chord_studio.text.barLabel
import com.kintmin.presentation.ui.chord_studio.text.label
import kotlin.time.Duration
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ChordStudioScreen(
    startingPoint: StartingPoint,
    navigateToBack: () -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
) {
    val viewModel = koinViewModel<ChordStudioViewModel>()
    val data by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is ChordStudioEvent.NavigateToMelodyEdit -> navigateToMelodyEdit(event.projectId)
                ChordStudioEvent.NavigateToBack -> navigateToBack()
                is ChordStudioEvent.ShowToast -> toaster.show(event.message)
                is ChordStudioEvent.Paste -> Unit
            }
        }
    }
    LaunchedEffect(startingPoint) { viewModel.sendIntent(ChordStudioIntent.OnSelectStartingPoint(startingPoint)) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(ChordStudioIntent.OnStop) }
    val songPosition = viewModel.songPosition.collectAsState()
    // 고르지 않은 쪽의 목록이 잠깐 보이지 않게 한다.
    if (data.startingPoint == startingPoint) {
        ChordStudioScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent, songPosition = songPosition)
    }
}

@Composable
fun ChordStudioScreen(
    navigateToBack: () -> Unit,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
    songPosition: State<Duration> = remember { mutableStateOf(Duration.ZERO) },
) {
    var isShowExitDialog by remember { mutableStateOf(false) }
    // 다시 연 화음에는 처음 고르는 자리가 없다.
    val leave = {
        if (data.stage == Stage.CHOOSING || data.isReopened) navigateToBack() else sendIntent(ChordStudioIntent.OnDiscardSong)
    }
    val exit = { if (data.isDirty) isShowExitDialog = true else leave() }
    val previousStage = data.previousStage
    val goBack = {
        when {
            // 곡에서 화음을 눌러 연 것이면 고른 것을 풀지 않고 곡으로 돌아간다.
            data.selectedLink != null && !data.isReopened -> sendIntent(ChordStudioIntent.OnSelectLink(null))
            data.selectedBar != null -> sendIntent(ChordStudioIntent.OnSelectBar(null))
            previousStage != null -> sendIntent(ChordStudioIntent.OnChangeStage(previousStage))
            else -> exit()
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        // 만들던 곡 위에 덮어 띄웠으면 처음 고르는 자리도 여기서 닫아야 한다.
        isBackEnabled = data.stage != Stage.CHOOSING || data.placement != null,
        onBackCompleted = goBack,
    )

    SongSaveDialog(
        saving = data.saving,
        onDismiss = { sendIntent(ChordStudioIntent.OnDismissSave) },
        onSave = { sendIntent(ChordStudioIntent.OnConfirmSave(it)) },
        onEditNotes = { sendIntent(ChordStudioIntent.OnClickEditNotes(it)) },
    )
    EditExitDialog(
        isShow = isShowExitDialog,
        onDismiss = { isShowExitDialog = false },
        onDiscard = leave,
        onSave = {
            isShowExitDialog = false
            data.made?.let { sendIntent(if (data.placement == null) ChordStudioIntent.OnClickSave(it) else ChordStudioIntent.OnClickPaste(it)) }
        },
        saveText = if (data.placement == null) "저장" else "반영",
    )

    val isSideBySide = isLandscapeWindow()
    val topBar = @Composable {
        val name = when {
            data.placement == null -> if (data.startingPoint == StartingPoint.THEME) "테마로 곡 만들기" else "화음 만들기"
            data.isReopened -> "붙인 화음"
            else -> "화음 붙이기"
        }
        val isChoosing = data.stage == Stage.CHOOSING
        val themeLabel = data.theme?.label.takeUnless { isChoosing }
        Column {
            DetailTopAppBar(
                title = themeLabel ?: name,
                overline = if (isChoosing) data.placement?.let { "${it.barLabel}부터" } else name.takeIf { themeLabel != null },
                onClickBack = exit,
                actions = { if (!isSideBySide) StageActions(data = data, sendIntent = sendIntent) },
            )
            if (!isChoosing) StageTabRow(data = data, onSelect = { sendIntent(ChordStudioIntent.OnChangeStage(it)) })
        }
    }
    val stateHolder = rememberSaveableStateHolder()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { if (!isSideBySide) topBar() },
        bottomBar = { ChordActionBar(data = data, sendIntent = sendIntent) },
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
            )
            .consumeWindowInsets(innerPadding)
        // 단계를 오가도 보던 곳이 그대로 남는다.
        stateHolder.SaveableStateProvider(key = data.stage) {
            ChordStagePanes(
                modifier = contentModifier,
                data = data,
                songPosition = songPosition,
                isSideBySide = isSideBySide,
                topBar = topBar,
                sideActions = {
                    Row(modifier = Modifier.padding(top = 12.dp)) { StageActions(data = data, sendIntent = sendIntent) }
                },
                bottomPadding = innerPadding.calculateBottomPadding(),
                sendIntent = sendIntent,
            )
        }
    }
}

/** 이 단계에서 한 것을 되돌린다. */
@Composable
private fun RowScope.StageActions(data: ChordStudioUiState, sendIntent: (ChordStudioIntent) -> Unit) {
    when (data.stage) {
        Stage.LINKING -> HistoryActions(
            canUndo = data.canUndo,
            canRedo = data.canRedo,
            onClickUndo = { sendIntent(ChordStudioIntent.OnClickUndo) },
            onClickRedo = { sendIntent(ChordStudioIntent.OnClickRedo) },
        )
        Stage.VARYING -> HistoryActions(
            canUndo = data.canUndoVariation,
            canRedo = data.canRedoVariation,
            onClickUndo = { sendIntent(ChordStudioIntent.OnClickUndoVariation) },
            onClickRedo = { sendIntent(ChordStudioIntent.OnClickRedoVariation) },
        )
        Stage.CHOOSING_TUNE, Stage.EDITING_TUNE -> HistoryActions(
            canUndo = data.canUndoTune,
            canRedo = data.canRedoTune,
            onClickUndo = { sendIntent(ChordStudioIntent.OnClickUndoTune) },
            onClickRedo = { sendIntent(ChordStudioIntent.OnClickRedoTune) },
        )
        Stage.CHOOSING, Stage.ARRANGING -> Unit
    }
}

@Composable
private fun RowScope.HistoryActions(canUndo: Boolean, canRedo: Boolean, onClickUndo: () -> Unit, onClickRedo: () -> Unit) {
    IconButton(onClick = onClickUndo, enabled = canUndo) {
        Icon(imageVector = Icons.AutoMirrored.Rounded.Undo, contentDescription = "되돌리기")
    }
    IconButton(onClick = onClickRedo, enabled = canRedo) {
        Icon(imageVector = Icons.AutoMirrored.Rounded.Redo, contentDescription = "다시하기")
    }
}

@Preview
@Composable
private fun StageActionsPreview() {
    JellyTubeTheme {
        Row {
            StageActions(
                data = ChordStudioUiState(stage = Stage.LINKING, progression = ChordProgression(ChordKind.MAJOR), canUndo = true),
                sendIntent = {},
            )
        }
    }
}

@Preview
@Composable
private fun ChordStudioScreenPreview() {
    JellyTubeTheme {
        ChordStudioScreen(navigateToBack = {}, data = ChordStudioUiState(), sendIntent = {})
    }
}

@Preview
@Composable
private fun ChordStudioScreenChordsPreview() {
    JellyTubeTheme {
        ChordStudioScreen(navigateToBack = {}, data = ChordStudioUiState(startingPoint = StartingPoint.CHORD), sendIntent = {})
    }
}

@Preview
@Composable
private fun ChordStudioScreenDirectPreview() {
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(
                stage = Stage.LINKING,
                progression = ChordProgression(ChordKind.MAJOR),
                chosenWay = ChoosingWay.DIRECT,
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ChordStudioScreenLinkingThemePreview() {
    val theme = SongTheme.RAINY_WINDOW
    val song = ChordStudioUiState().songOf(theme)
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(
                stage = Stage.LINKING,
                theme = theme,
                progression = song.progression,
                variation = song.variation,
                tune = song.tune,
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ChordStudioScreenArrangingPreview() {
    val theme = SongTheme.RAINY_WINDOW
    val song = ChordStudioUiState().songOf(theme)
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(
                stage = Stage.ARRANGING,
                theme = theme,
                progression = song.progression,
                variation = song.variation,
                tune = song.tune,
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ChordStudioScreenLinkingPreview() {
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(stage = Stage.LINKING, progression = ChordProgression(ChordKind.MAJOR)),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ChordStudioScreenLinkingFeelingPreview() {
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(stage = Stage.LINKING, progression = ChordProgression(ChordKind.DREAM)),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ChordStudioScreenVaryingPreview() {
    val song = ChordStudioUiState().songOf(SongTheme.RAINY_WINDOW)
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(
                stage = Stage.VARYING,
                progression = song.progression,
                variation = song.variation,
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ChordStudioScreenChoosingTunePreview() {
    val song = ChordStudioUiState().songOf(SongTheme.RAINY_WINDOW)
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(
                stage = Stage.CHOOSING_TUNE,
                progression = song.progression,
                variation = song.variation,
                tunes = recommendTunes(song, placement = null, feeling = null, count = 6),
                hasMoreTunes = true,
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ChordStudioScreenEditingTunePreview() {
    val song = ChordStudioUiState().songOf(SongTheme.RAINY_WINDOW)
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(
                stage = Stage.EDITING_TUNE,
                progression = song.progression,
                variation = song.variation,
                tune = song.tune,
            ),
            sendIntent = {},
        )
    }
}
