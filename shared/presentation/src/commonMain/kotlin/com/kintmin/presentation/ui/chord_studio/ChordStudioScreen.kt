package com.kintmin.presentation.ui.chord_studio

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
import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.rule.example
import com.kintmin.domain.chord_studio.rule.pitchesIn
import com.kintmin.domain.chord_studio.rule.recommendTunes
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.component.dialog.EditExitDialog
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.StartingPoint
import com.kintmin.presentation.ui.chord_studio.detail.ChordDetailSheet
import com.kintmin.presentation.ui.chord_studio.detail.TechniqueDetailSheet
import com.kintmin.presentation.ui.chord_studio.save.SaveButton
import com.kintmin.presentation.ui.chord_studio.save.SongSaveDialog
import com.kintmin.presentation.ui.chord_studio.text.barLabel
import com.kintmin.presentation.ui.chord_studio.text.label
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ChordStudioScreen(navigateToBack: () -> Unit, navigateToMelodyEdit: (projectId: Int) -> Unit) {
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
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(ChordStudioIntent.OnStop) }
    ChordStudioScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun ChordStudioScreen(
    navigateToBack: () -> Unit,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    var isShowExitDialog by remember { mutableStateOf(false) }
    val previousStage = data.previousStage
    val goBack = {
        when {
            // 곡에서 화음을 눌러 연 것이면 고른 것을 풀지 않고 곡으로 돌아간다.
            data.selectedLink != null && !data.isReopened -> sendIntent(ChordStudioIntent.OnSelectLink(null))
            previousStage != null -> sendIntent(ChordStudioIntent.OnChangeStage(previousStage))
            data.isDirty -> isShowExitDialog = true
            else -> navigateToBack()
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = previousStage != null || data.placement != null,
        onBackCompleted = goBack,
    )

    data.openedSample?.let { sample ->
        ChordDetailSheet(
            sample = sample,
            style = data.style,
            chords = sample.pitchesIn(data.placement),
            pressed = data.chordToShow(sample),
            isSounding = data.sounding?.sample == sample,
            onClickPlay = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
            onClickStart = (sample as? ChordSample.Single)?.let {
                { sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(it.chord))) }
            },
            onClickReplace = (sample as? ChordSample.Linked)?.takeIf { data.stage != Stage.LINKING }?.let {
                { sendIntent(ChordStudioIntent.OnSelectLink(it.progression.links.lastIndex)) }
            },
            // 이은 화음은 하나씩 떼지 않고 전체를 붙인다.
            placement = data.placement.takeIf { sample !is ChordSample.Linked },
            onClickPaste = { sendIntent(ChordStudioIntent.OnClickPaste(sample)) },
            onDismissRequest = { sendIntent(ChordStudioIntent.OnDismissChord) },
        )
    }
    SongSaveDialog(
        saving = data.saving,
        onDismiss = { sendIntent(ChordStudioIntent.OnDismissSave) },
        onSave = { sendIntent(ChordStudioIntent.OnConfirmSave(it)) },
        onEditNotes = { sendIntent(ChordStudioIntent.OnClickEditNotes(it)) },
    )
    val varied = data.varied
    EditExitDialog(
        isShow = isShowExitDialog,
        onDismiss = { isShowExitDialog = false },
        onDiscard = navigateToBack,
        onSave = {
            isShowExitDialog = false
            if (varied != null) sendIntent(ChordStudioIntent.OnClickPaste(varied))
        },
        saveText = "반영",
    )
    if (varied != null) {
        data.openedTechnique?.let { technique ->
            TechniqueDetailSheet(
                technique = technique,
                isSounding = data.sounding?.sample == varied,
                onClickPlay = { sendIntent(ChordStudioIntent.OnClickSample(varied)) },
                onClickRemove = { sendIntent(ChordStudioIntent.OnToggleTechnique(technique)) },
                onDismissRequest = { sendIntent(ChordStudioIntent.OnDismissTechnique) },
            )
        }
    }

    val isSideBySide = isLandscapeWindow()
    val saveButton = @Composable { modifier: Modifier ->
        // 마지막 단계에서는 저장이 곧 다음에 할 일이라 아래의 큰 단추가 맡는다.
        val sample = data.sampleToSave.takeIf { data.stage != Stage.ARRANGING }
        if (sample != null) SaveButton(modifier = modifier, onClick = { sendIntent(ChordStudioIntent.OnClickSave(sample)) })
    }
    val topBar = @Composable {
        val name = when {
            data.placement == null -> "화음 만들기"
            data.isReopened -> "붙인 화음"
            else -> "화음 붙이기"
        }
        DetailTopAppBar(
            title = when (data.stage) {
                Stage.CHOOSING -> name
                Stage.LINKING -> if (data.selectedLink == null) "화음 잇기" else "바꾸기"
                Stage.VARYING -> "화음 변주"
                Stage.CHOOSING_TUNE -> "고르기"
                Stage.EDITING_TUNE -> "다듬기"
                Stage.ARRANGING -> "곡으로 펼치기"
            },
            // 무엇을 고치는지까지 제목에 적으면 되돌리기 단추에 밀려 가로의 좁은 기둥에서 잘린다.
            overline = when (data.stage) {
                Stage.CHOOSING -> data.placement?.let { "${it.barLabel}부터" }
                Stage.LINKING, Stage.VARYING -> when {
                    data.selectedLink == null -> data.theme?.label ?: name
                    data.isReopened -> name
                    else -> "화음 잇기"
                }
                Stage.CHOOSING_TUNE, Stage.EDITING_TUNE -> "멜로디 얹기"
                Stage.ARRANGING -> data.theme?.label ?: name
            },
            onClickBack = goBack,
            actions = {
                when (data.stage) {
                    Stage.LINKING -> HistoryActions(
                        canUndo = data.canUndo,
                        canRedo = data.canRedo,
                        onClickUndo = { sendIntent(ChordStudioIntent.OnClickUndo) },
                        onClickRedo = { sendIntent(ChordStudioIntent.OnClickRedo) },
                    )
                    Stage.CHOOSING_TUNE, Stage.EDITING_TUNE -> HistoryActions(
                        canUndo = data.canUndoTune,
                        canRedo = data.canRedoTune,
                        onClickUndo = { sendIntent(ChordStudioIntent.OnClickUndoTune) },
                        onClickRedo = { sendIntent(ChordStudioIntent.OnClickRedoTune) },
                    )
                    Stage.CHOOSING, Stage.VARYING, Stage.ARRANGING -> Unit
                }
                if (!isSideBySide) saveButton(Modifier)
            },
        )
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
                isSideBySide = isSideBySide,
                topBar = topBar,
                sideAction = { saveButton(Modifier.padding(top = 12.dp)) },
                bottomPadding = innerPadding.calculateBottomPadding(),
                sendIntent = sendIntent,
            )
        }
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
private fun ChordStudioScreenEmptyPreview() {
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(
                startingPoint = StartingPoint.CHORD,
                feeling = ChordFeeling.SCARY,
                style = ChordEra.IMPRESSIONIST,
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
                chosenVariation = song.variation,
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
                chosenVariation = song.variation,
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
            data = ChordStudioUiState(
                stage = Stage.LINKING,
                style = ChordGenre.POP,
                progression = ChordProgression(ChordKind.MAJOR),
            ),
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
    val example = ChordGenre.JAZZ.example
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(
                stage = Stage.VARYING,
                style = ChordGenre.JAZZ,
                progression = example.progression,
                chosenVariation = example.variation,
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ChordStudioScreenChoosingTunePreview() {
    val example = ChordGenre.JAZZ.example
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(
                stage = Stage.CHOOSING_TUNE,
                progression = example.progression,
                chosenVariation = example.variation,
                tunes = recommendTunes(example, placement = null, feeling = null, count = 6),
                hasMoreTunes = true,
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ChordStudioScreenEditingTunePreview() {
    val example = ChordGenre.JAZZ.example
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(
                stage = Stage.EDITING_TUNE,
                progression = example.progression,
                chosenVariation = example.variation,
                tune = recommendTunes(example, placement = null, feeling = null, count = 1).first(),
            ),
            sendIntent = {},
        )
    }
}
