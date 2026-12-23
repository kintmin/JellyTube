package com.kintmin.presentation.ui.chord_studio

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.layout.SideColumnWidth
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.chord_studio.detail.ChordDetailSheet
import com.kintmin.presentation.ui.chord_studio.option.ChordOptionsView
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
    data.openedSample?.let { sample ->
        ChordDetailSheet(
            sample = sample,
            style = data.style,
            pressed = data.chordToShow(sample),
            isSounding = data.sounding?.sample == sample,
            onClickPlay = { sendIntent(ChordStudioIntent.OnClickSample(sample)) },
            onDismissRequest = { sendIntent(ChordStudioIntent.OnDismissChord) },
        )
    }

    val isSideBySide = isLandscapeWindow()
    val topBar = @Composable { DetailTopAppBar(title = "화음 만들기", onClickBack = navigateToBack) }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { if (!isSideBySide) topBar() },
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
        if (isSideBySide) {
            Row(modifier = contentModifier) {
                Column(modifier = Modifier.width(SideColumnWidth).fillMaxHeight()) {
                    topBar()
                    ChordOptionsView(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        data = data,
                        sendIntent = sendIntent,
                    )
                }
                // 고르는 자리와 따로 스크롤하므로, 새로 고르면 목록을 맨 위로 되돌려야 한다.
                val listState = key(data.feeling, data.style) { rememberLazyListState() }
                LazyColumn(modifier = Modifier.weight(1f).fillMaxHeight(), state = listState) {
                    chordSampleItems(data = data, hasOptionsAbove = false, sendIntent = sendIntent)
                }
            }
        } else {
            LazyColumn(modifier = contentModifier) {
                item { ChordOptionsView(data = data, sendIntent = sendIntent) }
                chordSampleItems(data = data, hasOptionsAbove = true, sendIntent = sendIntent)
            }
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
private fun ChordStudioScreenStylePreview() {
    JellyTubeTheme {
        ChordStudioScreen(
            navigateToBack = {},
            data = ChordStudioUiState(feeling = ChordFeeling.TENSE, style = ChordEra.ROMANTIC),
            sendIntent = {},
        )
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
