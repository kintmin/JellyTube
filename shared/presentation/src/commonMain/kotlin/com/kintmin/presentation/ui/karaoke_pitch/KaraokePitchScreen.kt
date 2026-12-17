package com.kintmin.presentation.ui.karaoke_pitch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.presentation.animation.rememberExtrapolatedPositionMs
import com.kintmin.presentation.designsystem.component.JellyTubeDropdownMenu
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.layout.isCompactWindowHeight
import com.kintmin.presentation.ui.karaoke_pitch.KaraokePitchUiState.Phase
import com.kintmin.presentation.ui.karaoke_pitch.dialog.KaraokePitchAnalysisExitDialog
import com.kintmin.presentation.ui.karaoke_pitch.dialog.KaraokePitchReanalyzeDialog
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchAnalysisView
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchCompactControlsView
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchControlsView
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchLyricsView
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchRollView
import com.kintmin.presentation.ui.karaoke_pitch.view.KaraokePitchTimeLabel
import com.kintmin.presentation.ui.karaoke_pitch.view.karaokePitchRollGestures
import com.kintmin.presentation.ui.karaoke_pitch_edit.navigation.KaraokePitchEditScreenRoute
import org.koin.compose.viewmodel.koinViewModel

/** 노래방처럼 음을 짚을 수 있게 한 화면에 이만큼만 보여 준다. 편집 화면처럼 넘겨 가며 본다. */
private const val INITIAL_VISIBLE_MS = 8_000L

/** 반음 칸을 이만큼 얇게 해 선율의 오르내림이 한눈에 들어오게 한다. 편집 화면은 손가락으로 칸을 골라야 해 그대로 둔다. */
private val PITCH_ROW_HEIGHT = 18.dp

@Composable
fun KaraokePitchScreen(
    navigateToBack: () -> Unit,
    navigateToNoteEdit: (KaraokePitchEditScreenRoute) -> Unit,
) {
    val viewModel = koinViewModel<KaraokePitchViewModel>()
    val data by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is KaraokePitchEvent.NavigateToNoteEdit -> navigateToNoteEdit(event.route)
            }
        }
    }
    LifecycleResumeEffect(Unit) {
        viewModel.sendIntent(KaraokePitchIntent.OnResume)
        onPauseOrDispose { }
    }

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
    val isCompactHeight = isCompactWindowHeight()
    val isAnalyzing = data.phase is Phase.Analyzing
    var isShowAnalysisExitDialog by remember { mutableStateOf(false) }
    var isShowReanalyzeDialog by remember { mutableStateOf(false) }

    // 저사양 기기에서는 분석이 몇 분 걸려, 한 번 잘못 누른 뒤로가기로 그 시간을 잃지 않게 묻는다
    val onBackPressed = {
        if (isAnalyzing) isShowAnalysisExitDialog = true else navigateToBack()
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = isAnalyzing,
    ) {
        isShowAnalysisExitDialog = true
    }

    KaraokePitchAnalysisExitDialog(
        isShow = isShowAnalysisExitDialog && isAnalyzing,
        onDismiss = { isShowAnalysisExitDialog = false },
        onConfirmExit = navigateToBack,
    )
    KaraokePitchReanalyzeDialog(
        isShow = isShowReanalyzeDialog,
        onDismiss = { isShowReanalyzeDialog = false },
        onConfirm = { sendIntent(KaraokePitchIntent.OnClickAnalyze) },
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = data.title.ifEmpty { "노래방 음정" },
                onClickBack = onBackPressed,
                expandedHeight = if (isCompactHeight) JellyTubeTopAppBarDefaults.compactHeight else JellyTubeTopAppBarDefaults.height,
                isExperimental = true,
                actions = {
                    if (data.phase is Phase.Analyzed) {
                        IconButton(onClick = { sendIntent(KaraokePitchIntent.OnClickNoteEdit) }) {
                            Icon(
                                modifier = Modifier.size(JellyTubeTopAppBarDefaults.iconSize),
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "음표 편집",
                            )
                        }
                        var isMenuExpanded by remember { mutableStateOf(false) }
                        IconButton(onClick = { isMenuExpanded = true }) {
                            Icon(
                                modifier = Modifier.size(JellyTubeTopAppBarDefaults.iconSize),
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "더보기",
                            )
                        }
                        JellyTubeDropdownMenu(
                            expanded = isMenuExpanded,
                            onDismissRequest = { isMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("다시 분석") },
                                onClick = {
                                    isMenuExpanded = false
                                    isShowReanalyzeDialog = true
                                },
                            )
                        }
                    }
                },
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

        val roll: @Composable (Modifier) -> Unit = { modifier ->
            Box(modifier = modifier) {
                KaraokePitchRollView(
                    modifier = Modifier.fillMaxSize(),
                    viewport = viewport,
                    notes = data.notes,
                    positionMs = positionMs,
                    gestures = { karaokePitchRollGestures(viewport) { ms -> sendIntent(KaraokePitchIntent.OnSeek(ms)) } },
                    rowHeight = PITCH_ROW_HEIGHT,
                )
                KaraokePitchTimeLabel(
                    modifier = Modifier.align(Alignment.TopEnd),
                    positionMs = data.positionMs,
                    durationMs = data.durationMs,
                )
            }
        }
        val bottom: @Composable () -> Unit = {
            KaraokePitchLyricsView(
                modifier = Modifier,
                lyrics = data.lyrics,
                hasLyricsFile = data.hasLyricsFile,
                positionMs = data.positionMs,
                isPlaying = data.isPlaying,
            )
            KaraokePitchControlsView(
                modifier = Modifier,
                isPlaying = data.isPlaying,
                guideVolume = data.guideVolume,
                originalVolume = data.originalVolume,
                onClickPlayPause = { sendIntent(KaraokePitchIntent.OnClickPlayPause) },
                onChangeGuideVolume = { sendIntent(KaraokePitchIntent.OnChangeGuideVolume(it)) },
                onChangeOriginalVolume = { sendIntent(KaraokePitchIntent.OnChangeOriginalVolume(it)) },
            )
        }

        // 낮은 창에서는 음표 화면을 가로로 길게 두려고, 가사와 조작부를 아래 한 줄에 모은다
        if (isCompactHeight) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                roll(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KaraokePitchLyricsView(
                        modifier = Modifier.weight(1f),
                        lyrics = data.lyrics,
                        hasLyricsFile = data.hasLyricsFile,
                        positionMs = data.positionMs,
                        isPlaying = data.isPlaying,
                        contentPadding = PaddingValues(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    )
                    KaraokePitchCompactControlsView(
                        modifier = Modifier.padding(end = 16.dp),
                        isPlaying = data.isPlaying,
                        guideVolume = data.guideVolume,
                        originalVolume = data.originalVolume,
                        onClickPlayPause = { sendIntent(KaraokePitchIntent.OnClickPlayPause) },
                        onChangeGuideVolume = { sendIntent(KaraokePitchIntent.OnChangeGuideVolume(it)) },
                        onChangeOriginalVolume = { sendIntent(KaraokePitchIntent.OnChangeOriginalVolume(it)) },
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                roll(Modifier.weight(1f))
                bottom()
            }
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
