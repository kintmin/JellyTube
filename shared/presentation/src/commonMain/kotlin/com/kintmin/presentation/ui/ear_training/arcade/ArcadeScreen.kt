package com.kintmin.presentation.ui.ear_training.arcade

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.component.sea_creature.SeaLight
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.common.waterColorsAt
import org.koin.compose.viewmodel.koinViewModel

private const val SINK_MILLIS = 600

/** 더 높이면 게임이 모두 첫 화면에 들어가지 않는다. */
private val SCENE_HEIGHT = 128.dp
private val LANDSCAPE_SCENE_HEIGHT = 92.dp

@Composable
fun ArcadeScreen(navigateToBack: () -> Unit, navigateToRun: (ArcadeGame?) -> Unit) {
    val viewModel = koinViewModel<ArcadeViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(ArcadeIntent.OnStop) }
    ArcadeScreen(navigateToBack = navigateToBack, navigateToRun = navigateToRun, data = data, sendIntent = viewModel::sendIntent)
}

/** 골라 둔 게임의 최고 기록만큼 물이 깊어진다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcadeScreen(
    navigateToBack: () -> Unit,
    navigateToRun: (ArcadeGame?) -> Unit,
    data: ArcadeUiState?,
    sendIntent: (ArcadeIntent) -> Unit,
) {
    val depth = animateFloatAsState(
        targetValue = data?.run { bests[selected] }?.toFloat() ?: 0f,
        animationSpec = tween(SINK_MILLIS),
        label = "depth",
    )
    Scaffold(
        modifier = Modifier.fillMaxSize().drawBehind { drawRect(Brush.verticalGradient(waterColorsAt(depth.value))) },
        containerColor = Color.Transparent,
        contentColor = JellyTubeTheme.colors.overlayContent,
        topBar = {
            DetailTopAppBar(
                title = "아케이드",
                onClickBack = navigateToBack,
                colors = JellyTubeTopAppBarDefaults.colors(containerColor = Color.Transparent),
            )
        },
        bottomBar = {
            if (data != null) {
                BottomActionBar {
                    BottomActionButton(
                        text = "시작",
                        onClick = {
                            // 화면이 넘어가는 동안까지 들려주면 판의 첫 소리와 겹친다.
                            sendIntent(ArcadeIntent.OnStop)
                            navigateToRun(data.selected)
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        if (data == null) return@Scaffold
        val layoutDirection = LocalLayoutDirection.current
        val contentModifier = Modifier.fillMaxSize().padding(
            start = innerPadding.calculateStartPadding(layoutDirection),
            top = innerPadding.calculateTopPadding(),
            end = innerPadding.calculateEndPadding(layoutDirection),
        )
        val bottomSpace = @Composable { Spacer(Modifier.height(innerPadding.calculateBottomPadding())) }
        val isLandscape = isLandscapeWindow()
        val sceneHeight = if (isLandscape) LANDSCAPE_SCENE_HEIGHT else SCENE_HEIGHT
        val hero = @Composable {
            ArcadeHeroView(data = data, sceneHeight = sceneHeight, onClickSample = { sendIntent(ArcadeIntent.OnClickSample(it)) })
        }
        val games = @Composable {
            ArcadeGamesView(
                modifier = Modifier.padding(horizontal = screenHorizontalMargin),
                selected = data.selected,
                bests = data.bests,
                onSelect = { sendIntent(ArcadeIntent.OnSelectGame(it)) },
            )
        }
        SeaLight(modifier = Modifier.fillMaxWidth().height(innerPadding.calculateTopPadding() + sceneHeight))
        if (isLandscape) {
            Row(modifier = contentModifier) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    hero()
                    bottomSpace()
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    games()
                    bottomSpace()
                }
            }
        } else {
            Column(modifier = contentModifier.verticalScroll(rememberScrollState())) {
                hero()
                games()
                bottomSpace()
            }
        }
    }
}

@Preview
@Composable
private fun ArcadeScreenPreview() {
    JellyTubeTheme {
        ArcadeScreen(
            navigateToBack = {},
            navigateToRun = {},
            data = ArcadeUiState.of(ArcadeGame.INTERVAL).copy(
                bests = mapOf(null to 12, ArcadeGame.CHORD_KIND to 18, ArcadeGame.INTERVAL to 7),
                creature = SeaCreature.SPINY_LOBSTER,
            ),
            sendIntent = {},
        )
    }
}
