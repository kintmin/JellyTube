package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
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
import com.kintmin.domain.chord_studio.rule.example
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.detail.ChordDetailSheet
import com.kintmin.presentation.ui.chord_studio.detail.TechniqueDetailSheet
import com.kintmin.presentation.ui.chord_studio.link.LinkedChordsView
import com.kintmin.presentation.ui.chord_studio.link.nextChordItems
import com.kintmin.presentation.ui.chord_studio.option.ChordOptionsView
import com.kintmin.presentation.ui.chord_studio.option.LinkOptionsView
import com.kintmin.presentation.ui.chord_studio.option.VaryOptionsView
import com.kintmin.presentation.ui.chord_studio.sample.chordSampleItems
import com.kintmin.presentation.ui.chord_studio.vary.ChosenTechniquesView
import com.kintmin.presentation.ui.chord_studio.vary.techniqueItems
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ChordStudioScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<ChordStudioViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(ChordStudioIntent.OnStop) }
    ChordStudioScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun ChordStudioScreen(
    navigateToBack: () -> Unit,
    data: ChordStudioUiState,
    sendIntent: (ChordStudioIntent) -> Unit,
) {
    val previousStage = data.stage.previous
    val goBack = {
        if (previousStage == null) navigateToBack() else sendIntent(ChordStudioIntent.OnChangeStage(previousStage))
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = previousStage != null,
        onBackCompleted = goBack,
    )

    data.openedSample?.let { sample ->
        ChordDetailSheet(
            sample = sample,
            style = data.style,
            pressed = data.chordToShow(sample),
            isSounding = data.sounding?.sample == sample,
            onClickPlay = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
            onClickStart = (sample as? ChordSample.Single)?.let {
                { sendIntent(ChordStudioIntent.OnStartLinking(ChordProgression(it.kind))) }
            },
            onDismissRequest = { sendIntent(ChordStudioIntent.OnDismissChord) },
        )
    }
    val varied = data.varied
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
    val topBar = @Composable {
        DetailTopAppBar(
            title = data.stage.title,
            overline = Stage.CHOOSING.title.takeIf { data.stage != Stage.CHOOSING },
            onClickBack = goBack,
            actions = { if (data.stage == Stage.LINKING) HistoryActions(data = data, sendIntent = sendIntent) },
        )
    }
    val stateHolder = rememberSaveableStateHolder()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { if (!isSideBySide) topBar() },
        bottomBar = {
            if (data.progression != null && data.stage != Stage.VARYING) {
                val isChoosing = data.stage == Stage.CHOOSING
                BottomActionBar {
                    BottomActionButton(
                        text = if (isChoosing) "잇던 화음으로 돌아가기" else "변주하기",
                        onClick = { sendIntent(ChordStudioIntent.OnChangeStage(if (isChoosing) Stage.LINKING else Stage.VARYING)) },
                    )
                }
            }
        },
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
        // 고르고 잇고 변주하는 자리를 오가도 보던 곳이 그대로 남는다.
        stateHolder.SaveableStateProvider(key = data.stage) {
            // 가로에서는 고르는 자리와 목록이 따로 스크롤되므로, 새로 고르면 목록을 맨 위로 되돌려야 한다.
            if (data.stage == Stage.CHOOSING || varied == null) {
                ChordPanes(
                    modifier = contentModifier,
                    isSideBySide = isSideBySide,
                    topBar = topBar,
                    options = { ChordOptionsView(modifier = it, data = data, sendIntent = sendIntent) },
                    listState = key(listOf(data.feeling, data.style).takeIf { isSideBySide }) { rememberLazyListState() },
                    bottomPadding = innerPadding.calculateBottomPadding(),
                ) {
                    chordSampleItems(data = data, hasOptionsAbove = !isSideBySide, sendIntent = sendIntent)
                }
            } else if (data.stage == Stage.LINKING) {
                val progression = varied.progression
                ChordPanes(
                    modifier = contentModifier,
                    isSideBySide = isSideBySide,
                    topBar = topBar,
                    pinned = {
                        LinkedChordsView(
                            progression = progression,
                            whole = ChordSample.Linked(progression),
                            data = data,
                            sendIntent = sendIntent,
                        )
                    },
                    options = { LinkOptionsView(modifier = it, progression = progression, data = data, sendIntent = sendIntent) },
                    listState = key(progression, listOf(data.feeling, data.style).takeIf { isSideBySide }) { rememberLazyListState() },
                    bottomPadding = innerPadding.calculateBottomPadding(),
                ) {
                    nextChordItems(progression = progression, data = data, hasOptionsAbove = !isSideBySide, sendIntent = sendIntent)
                }
            } else {
                val progression = varied.progression
                ChordPanes(
                    modifier = contentModifier,
                    isSideBySide = isSideBySide,
                    topBar = topBar,
                    pinned = {
                        LinkedChordsView(progression = progression, whole = varied, data = data, sendIntent = sendIntent)
                        ChosenTechniquesView(
                            techniques = data.variation.techniques,
                            onClick = { sendIntent(ChordStudioIntent.OnClickShowTechnique(it)) },
                        )
                    },
                    options = { VaryOptionsView(modifier = it, data = data, sendIntent = sendIntent) },
                    listState = key(listOf(data.style, data.techniqueGroup).takeIf { isSideBySide }) { rememberLazyListState() },
                    bottomPadding = innerPadding.calculateBottomPadding(),
                ) {
                    techniqueItems(progression = progression, data = data, hasOptionsAbove = !isSideBySide, sendIntent = sendIntent)
                }
            }
        }
    }
}

private val Stage.title: String
    get() = when (this) {
        Stage.CHOOSING -> "화음 만들기"
        Stage.LINKING -> "화음 잇기"
        Stage.VARYING -> "화음 변주"
    }

@Composable
private fun RowScope.HistoryActions(data: ChordStudioUiState, sendIntent: (ChordStudioIntent) -> Unit) {
    IconButton(onClick = { sendIntent(ChordStudioIntent.OnClickUndo) }, enabled = data.canUndo) {
        Icon(imageVector = Icons.AutoMirrored.Rounded.Undo, contentDescription = "되돌리기")
    }
    IconButton(onClick = { sendIntent(ChordStudioIntent.OnClickRedo) }, enabled = data.canRedo) {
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
private fun ChordStudioScreenEmptyPreview() {
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(feeling = ChordFeeling.SCARY, style = ChordEra.IMPRESSIONIST),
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
