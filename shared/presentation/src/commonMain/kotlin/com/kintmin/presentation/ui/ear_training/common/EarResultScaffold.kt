package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.GrowthTimeline
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.presentation.animation.rememberPlayedSeconds
import com.kintmin.presentation.component.sea_creature.GrowingCreatureTank
import com.kintmin.presentation.component.sea_creature.GrowthSummary
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank
import com.kintmin.presentation.component.sea_creature.settledAt
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.screen.windowSize

/** 세로에서 바다가 차지하는 창 높이의 몫. 더 크면 결과의 글이 첫 화면에서 밀려난다. */
private const val SEA_HEIGHT_RATIO = .34f

/**
 * 다 풀고 난 뒤의 틀. 바다 생물 [growth] 아래에, 가로에서는 옆에 결과의 글을 놓는다. 이번에 자랐으면 [timeline] 대로 자라는 것부터
 * 보이고, 보이기 시작할 때 [onStartScene] 으로 낼 소리를 넘긴다.
 */
@Composable
internal fun EarResultScaffold(
    growth: SeaCreatureGrowth?,
    timeline: GrowthTimeline?,
    onStartScene: (CueSound) -> Unit,
    bottomBar: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val seconds = timeline?.let { rememberPlayedSeconds(duration = it.settledAt, onStart = { onStartScene(it.sound()) }) }
    val summary = @Composable { modifier: Modifier ->
        if (timeline != null && seconds != null) {
            GrowthSummary(
                modifier = modifier.padding(bottom = 20.dp),
                timeline = timeline,
                seconds = seconds,
                horizontalPadding = screenHorizontalMargin,
            )
        }
    }
    Scaffold(modifier = Modifier.fillMaxSize(), bottomBar = bottomBar) { innerPadding ->
        val statusBarHeight = innerPadding.calculateTopPadding()
        val bottomSpace = @Composable { Spacer(Modifier.height(innerPadding.calculateBottomPadding())) }
        if (isLandscapeWindow()) {
            Row(modifier = Modifier.fillMaxSize().padding(end = innerPadding.calculateEndPadding(LocalLayoutDirection.current))) {
                if (growth != null) {
                    ResultSea(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        growth = growth,
                        timeline = timeline,
                        seconds = seconds,
                        edge = SeaEdge.END,
                        contentPadding = PaddingValues(start = 24.dp, top = statusBarHeight, end = 48.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(top = statusBarHeight)
                        .verticalScroll(rememberScrollState()),
                ) {
                    summary(Modifier.padding(top = 16.dp))
                    content(if (timeline == null) Modifier.padding(top = 16.dp) else Modifier)
                    bottomSpace()
                }
            }
        } else {
            val seaHeight = with(LocalDensity.current) { (windowSize().height * SEA_HEIGHT_RATIO).toDp() }
            val scrollState = rememberScrollState()
            val background = MaterialTheme.colorScheme.background
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // 올린 글이 상태 표시줄의 아이콘과 겹치지 않게 덮는다.
                    .drawWithContent {
                        drawContent()
                        val progress = (scrollState.value / seaHeight.toPx()).coerceAtMost(1f)
                        drawRect(color = background, size = size.copy(height = statusBarHeight.toPx()), alpha = progress)
                    }
                    .verticalScroll(scrollState),
            ) {
                if (growth != null) {
                    ResultSea(
                        modifier = Modifier.fillMaxWidth().height(seaHeight),
                        growth = growth,
                        timeline = timeline,
                        seconds = seconds,
                        edge = SeaEdge.BOTTOM,
                        contentPadding = PaddingValues(start = 12.dp, top = statusBarHeight, end = 12.dp, bottom = seaHeight * .16f),
                    )
                }
                summary(Modifier)
                content(Modifier)
                bottomSpace()
            }
        }
    }
}

@Composable
private fun ResultSea(
    growth: SeaCreatureGrowth,
    timeline: GrowthTimeline?,
    seconds: State<Float>?,
    edge: SeaEdge,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val tankModifier = modifier
        .shadeTop(JellyTubeTheme.colors.overlayScrimSoft, contentPadding.calculateTopPadding())
        .fadeInto(MaterialTheme.colorScheme.background, edge)
    if (timeline == null || seconds == null) {
        SeaCreatureTank(modifier = tankModifier, growth = growth, contentPadding = contentPadding)
    } else {
        GrowingCreatureTank(modifier = tankModifier, timeline = timeline, seconds = seconds, contentPadding = contentPadding)
    }
}

@Preview
@Composable
private fun EarResultScaffoldPreview() {
    JellyTubeTheme {
        EarResultScaffold(
            growth = SeaCreatureGrowth(140),
            timeline = GrowthTimeline.of(SeaCreatureGrowth(128), SeaCreatureGrowth(140), hitCount = 12),
            onStartScene = {},
            bottomBar = { ResultActionBar(secondaryText = "한 번 더", onClickSecondary = {}, primaryText = "마치기", onClickPrimary = {}) },
            content = { modifier -> Text(modifier = modifier, text = "통과했습니다") },
        )
    }
}

@Preview
@Composable
private fun ResultSeaPreview() {
    JellyTubeTheme {
        ResultSea(
            modifier = Modifier.fillMaxWidth().height(280.dp),
            growth = SeaCreatureGrowth(140),
            timeline = null,
            seconds = null,
            edge = SeaEdge.BOTTOM,
            contentPadding = PaddingValues(12.dp),
        )
    }
}
