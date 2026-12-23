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
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.chord_studio.detail.ChordDetailSheet
import com.kintmin.presentation.ui.chord_studio.link.LinkedChordsView
import com.kintmin.presentation.ui.chord_studio.link.nextChordItems
import com.kintmin.presentation.ui.chord_studio.option.ChordOptionsView
import com.kintmin.presentation.ui.chord_studio.option.LinkOptionsView
import com.kintmin.presentation.ui.chord_studio.sample.chordSampleItems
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
    val linking = data.progression.takeIf { data.isLinking }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = linking != null,
    ) {
        sendIntent(ChordStudioIntent.OnCloseLinking)
    }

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

    val isSideBySide = isLandscapeWindow()
    val topBar = @Composable {
        DetailTopAppBar(
            title = if (linking == null) "화음 만들기" else "화음 잇기",
            overline = if (linking == null) null else "화음 만들기",
            onClickBack = { if (linking == null) navigateToBack() else sendIntent(ChordStudioIntent.OnCloseLinking) },
            actions = { if (linking != null) HistoryActions(data = data, sendIntent = sendIntent) },
        )
    }
    val stateHolder = rememberSaveableStateHolder()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { if (!isSideBySide) topBar() },
        bottomBar = {
            if (linking == null && data.progression != null) {
                BottomActionBar {
                    BottomActionButton(
                        text = "잇던 화음으로 돌아가기",
                        onClick = { sendIntent(ChordStudioIntent.OnClickResumeLinking) },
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
        // 화음을 고르는 자리와 잇는 자리를 오가도 보던 곳이 그대로 남는다.
        stateHolder.SaveableStateProvider(key = data.isLinking) {
            // 가로에서는 고르는 자리와 목록이 따로 스크롤되므로, 새로 고르면 목록을 맨 위로 되돌려야 한다.
            if (linking == null) {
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
            } else {
                ChordPanes(
                    modifier = contentModifier,
                    isSideBySide = isSideBySide,
                    topBar = topBar,
                    pinned = { LinkedChordsView(progression = linking, data = data, sendIntent = sendIntent) },
                    options = { LinkOptionsView(modifier = it, progression = linking, data = data, sendIntent = sendIntent) },
                    listState = key(linking, data.style.takeIf { isSideBySide }) { rememberLazyListState() },
                    bottomPadding = innerPadding.calculateBottomPadding(),
                ) {
                    nextChordItems(progression = linking, data = data, hasOptionsAbove = !isSideBySide, sendIntent = sendIntent)
                }
            }
        }
    }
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
                style = ChordGenre.POP,
                progression = ChordProgression(ChordKind.MAJOR),
                isLinking = true,
            ),
            sendIntent = {},
        )
    }
}
