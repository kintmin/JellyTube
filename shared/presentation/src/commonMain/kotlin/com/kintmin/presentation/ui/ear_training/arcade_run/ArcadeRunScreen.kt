package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.layout.SideColumnWidth
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.CountdownView
import com.kintmin.presentation.ui.ear_training.common.NewCreatureGate
import com.kintmin.presentation.ui.ear_training.common.WaterActionBar
import com.kintmin.presentation.ui.ear_training.common.waterColorsAt
import org.koin.compose.viewmodel.koinViewModel

private const val SINK_MILLIS = 600

@Composable
fun ArcadeRunScreen(
    navigateToBack: () -> Unit,
    navigateToLesson: (EarLesson) -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToShareCreature: (SeaCreatureGrowth) -> Unit,
) {
    val viewModel = koinViewModel<ArcadeRunViewModel>()
    val data by viewModel.uiState.collectAsState()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(ArcadeRunIntent.OnPause) }
    NewCreatureGate(
        previous = data.previousGrowth,
        growth = data.growth,
        isFinished = data.phase == Phase.OVER,
        onLeave = navigateToBack,
        onStartScene = { viewModel.sendIntent(ArcadeRunIntent.OnStartScene(it)) },
        onSkipScene = { viewModel.sendIntent(ArcadeRunIntent.OnSkipScene) },
        onClickShare = navigateToShareCreature,
    ) { leave ->
        ArcadeRunScreen(
            navigateToBack = leave,
            navigateToLesson = navigateToLesson,
            navigateToWrongAnswerNote = navigateToWrongAnswerNote,
            data = data,
            sendIntent = viewModel::sendIntent,
        )
        JellyTubeConfirmDialog(
            // 나가는 화면도 가려진 것으로 쳐서 멈추므로, 보이는 동안에만 묻는다.
            showDialog = data.isPaused && lifecycleState.isAtLeast(Lifecycle.State.STARTED),
            title = "잠시 멈췄습니다",
            message = "지금까지 맞힌 것은 기록에 남습니다. 계속하면 듣던 문제를 처음부터 다시 들려 드립니다.",
            dismissText = "계속하기",
            confirmText = "그만하기",
            confirmStyle = ConfirmStyle.Destructive,
            onConfirm = {
                viewModel.sendIntent(ArcadeRunIntent.OnQuit)
                leave()
            },
            onDismiss = { viewModel.sendIntent(ArcadeRunIntent.OnResume) },
        )
    }
}

@Composable
fun ArcadeRunScreen(
    navigateToBack: () -> Unit,
    navigateToLesson: (EarLesson) -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    data: ArcadeRunUiState,
    sendIntent: (ArcadeRunIntent) -> Unit,
) {
    // 나가면 하던 판이 끝나므로, 답한 것이 있으면 멈추고 먼저 묻는다.
    val endsRun = data.phase != Phase.OVER && data.run.answeredCount > 0
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = endsRun,
    ) {
        sendIntent(ArcadeRunIntent.OnPause)
    }
    val depth = animateFloatAsState(targetValue = data.run.hitCount.toFloat(), animationSpec = tween(SINK_MILLIS), label = "depth")
    Scaffold(
        modifier = Modifier.fillMaxSize().drawBehind { drawRect(Brush.verticalGradient(waterColorsAt(depth.value))) },
        containerColor = Color.Transparent,
        contentColor = JellyTubeTheme.colors.overlayContent,
        bottomBar = {
            if (data.phase == Phase.OVER) {
                WaterActionBar(
                    secondaryText = "나가기",
                    onClickSecondary = navigateToBack,
                    primaryText = "한 판 더",
                    onClickPrimary = { sendIntent(ArcadeRunIntent.OnClickRestart) },
                )
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
        val stage = @Composable { modifier: Modifier ->
            ArcadeStagePane(
                modifier = modifier,
                data = data,
                onClickClose = { if (endsRun) sendIntent(ArcadeRunIntent.OnPause) else navigateToBack() },
                sendIntent = sendIntent,
            )
        }
        val choices = @Composable {
            ArcadeChoicesView(
                modifier = Modifier.padding(screenHorizontalMargin),
                data = data,
                sendIntent = sendIntent,
            )
        }
        when {
            data.phase == Phase.OVER -> ArcadeResultView(
                modifier = contentModifier,
                data = data,
                onStartScene = { sendIntent(ArcadeRunIntent.OnStartScene(it)) },
                onClickMissedSound = { sendIntent(ArcadeRunIntent.OnClickMissedSound(it)) },
                onClickNote = navigateToWrongAnswerNote,
                onClickPractice = navigateToLesson,
            )

            isLandscapeWindow() -> Row(modifier = contentModifier) {
                stage(Modifier.width(SideColumnWidth).fillMaxHeight())
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) { choices() }
            }

            else -> Column(modifier = contentModifier, horizontalAlignment = Alignment.CenterHorizontally) {
                stage(Modifier.weight(1f).fillMaxWidth())
                choices()
            }
        }
        Box(modifier = contentModifier, contentAlignment = Alignment.Center) { CountdownView(countdown = data.sounding?.countdown) }
    }
}

@Preview
@Composable
private fun ArcadeRunScreenPreview() {
    JellyTubeTheme {
        ArcadeRunScreen(
            navigateToBack = {},
            navigateToLesson = {},
            navigateToWrongAnswerNote = {},
            data = ArcadeRunUiState.of(game = null).copy(phase = Phase.ASKING),
            sendIntent = {},
        )
    }
}
