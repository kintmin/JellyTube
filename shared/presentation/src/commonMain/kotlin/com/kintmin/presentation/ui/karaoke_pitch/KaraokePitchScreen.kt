package com.kintmin.presentation.ui.karaoke_pitch

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.animation.rememberExtrapolatedPositionMs
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.DetailTopAppBar
import com.kintmin.presentation.ui.custom_ui.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.karaoke_pitch.KaraokePitchUiState.Phase
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchAnalysisView
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchControlsView
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchLyricsView
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchRollView
import org.koin.compose.viewmodel.koinViewModel

/** 노래방처럼 음을 짚을 수 있게 한 화면에 이만큼만 보여 준다. 편집 화면처럼 넘겨 가며 본다. */
private const val INITIAL_VISIBLE_MS = 8_000L

@Composable
fun KaraokePitchScreen(
    navigateToBack: () -> Unit,
) {
    val viewModel = koinViewModel<KaraokePitchViewModel>()
    val data by viewModel.uiState.collectAsState()

    KaraokePitchScreen(
        navigateToBack = navigateToBack,
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun KaraokePitchScreen(
    navigateToBack: () -> Unit,
    data: KaraokePitchUiState,
    sendIntent: (KaraokePitchIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = data.title.ifEmpty { "노래방 음정" },
                onClickBack = navigateToBack,
            )
        },
    ) { innerPadding ->
        if (data.phase !is Phase.Analyzed) {
            KaraokePitchAnalysisView(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxWidth()
                    .padding(top = 96.dp),
                phase = data.phase,
                onClickAnalyze = { sendIntent(KaraokePitchIntent.OnClickAnalyze) },
                onClickCancel = { sendIntent(KaraokePitchIntent.OnClickCancelAnalysis) },
            )
            return@Scaffold
        }

        // 끝 뒤로는 넘기지 않는다. 편집과 달리 끝 너머에 다룰 것이 없다.
        val viewport = rememberTimelineViewportState(initialVisibleMs = INITIAL_VISIBLE_MS, maxVisibleRatio = 1f)
        val positionMs = rememberExtrapolatedPositionMs(data.positionMs, data.isPlaying)
        SideEffect { viewport.updateContent(data.durationMs) }
        LaunchedEffect(data.isPlaying) {
            if (data.isPlaying) viewport.resumeFollow()
        }
        LaunchedEffect(data.positionMs) {
            viewport.follow(data.positionMs)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            KaraokePitchRollView(
                modifier = Modifier.weight(1f),
                viewport = viewport,
                notes = data.notes,
                positionMs = positionMs,
                onSeek = { sendIntent(KaraokePitchIntent.OnSeek(it)) },
            )
            KaraokePitchLyricsView(
                modifier = Modifier,
                lyrics = data.lyrics,
                hasLyricsFile = data.hasLyricsFile,
                positionMs = data.positionMs,
            )
            KaraokePitchControlsView(
                modifier = Modifier,
                positionMs = data.positionMs,
                durationMs = data.durationMs,
                isPlaying = data.isPlaying,
                guideVolume = data.guideVolume,
                originalVolume = data.originalVolume,
                onClickPlayPause = { sendIntent(KaraokePitchIntent.OnClickPlayPause) },
                onChangeGuideVolume = { sendIntent(KaraokePitchIntent.OnChangeGuideVolume(it)) },
                onChangeOriginalVolume = { sendIntent(KaraokePitchIntent.OnChangeOriginalVolume(it)) },
            )
        }
    }
}

@Preview
@Composable
private fun KaraokePitchScreenPreview() {
    JellyTubeTheme {
        KaraokePitchScreen(
            navigateToBack = {},
            data = KaraokePitchUiState.getMock(),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun KaraokePitchScreenNotAnalyzedPreview() {
    JellyTubeTheme {
        KaraokePitchScreen(
            navigateToBack = {},
            data = KaraokePitchUiState.getMock().copy(phase = Phase.NotAnalyzed(downloadBytes = 108_000_000)),
            sendIntent = {},
        )
    }
}
