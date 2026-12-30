package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionBarDefaults
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.arcade.title
import com.kintmin.presentation.ui.ear_training.common.NewBadgesView
import com.kintmin.presentation.ui.ear_training.rhythm_test.missedCellsText

private val CARD_MAX_WIDTH = 480.dp

@Composable
internal fun ArcadeResultView(data: ArcadeRunUiState, onClickPractice: (EarLesson) -> Unit, modifier: Modifier = Modifier) {
    val contentModifier = modifier.padding(horizontal = screenHorizontalMargin)
    if (isLandscapeWindow()) {
        Row(modifier = contentModifier, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            ResultColumn(modifier = Modifier.weight(1f)) { ReachedDepth(data = data) }
            ResultColumn(modifier = Modifier.weight(1f)) { ResultCards(data, onClickPractice) }
        }
    } else {
        ResultColumn(modifier = contentModifier) {
            ReachedDepth(modifier = Modifier.padding(bottom = 20.dp), data = data)
            ResultCards(data, onClickPractice)
        }
    }
}

/** 다 들어가면 가운데에 서고, 모자라면 스크롤한다. */
@Composable
private fun ResultColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

@Composable
private fun ResultCards(data: ArcadeRunUiState, onClickPractice: (EarLesson) -> Unit) {
    val cardModifier = Modifier.widthIn(max = CARD_MAX_WIDTH).fillMaxWidth()
    val previous = data.previousGrowth
    val growth = data.growth
    if (previous != null && growth != null && growth != previous) {
        ArcadeGrowthCard(modifier = cardModifier, previous = previous, growth = growth)
    }
    if (data.newBadges.isNotEmpty()) {
        Surface(
            modifier = cardModifier,
            shape = MaterialTheme.shapes.large,
            color = JellyTubeTheme.colors.overlayScrimSoft,
            contentColor = JellyTubeTheme.colors.overlayContent,
        ) {
            NewBadgesView(modifier = Modifier.padding(20.dp), badges = data.newBadges)
        }
    }
    data.question.missText?.let { LastMissCard(modifier = cardModifier, data = data, missText = it, onClickPractice = onClickPractice) }
}

@Composable
private fun ReachedDepth(data: ArcadeRunUiState, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        DepthText(
            depth = data.run.hitCount,
            style = MaterialTheme.typography.displayLarge,
            unitStyle = MaterialTheme.typography.headlineMedium,
        )
        data.bestText?.let { Text(text = it, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun LastMissCard(
    data: ArcadeRunUiState,
    missText: String,
    onClickPractice: (EarLesson) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = colors.overlayScrimSoft,
        contentColor = colors.overlayContent,
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "마지막으로 틀린 문제",
                style = MaterialTheme.typography.labelLarge,
                color = colors.overlayContentSecondary,
            )
            Text(text = data.stage.game.title, style = MaterialTheme.typography.titleMedium)
            Text(
                modifier = Modifier.padding(top = 8.dp),
                text = missText,
                style = MaterialTheme.typography.bodyLarge,
            )
            OutlinedButton(
                modifier = Modifier.padding(top = 12.dp).fillMaxWidth().heightIn(min = 48.dp),
                colors = JellyTubeButtonColors.secondary(),
                border = BorderStroke(1.dp, colors.overlayContentMuted),
                onClick = { onClickPractice(data.stage.lesson) },
            ) {
                Text("이 소리 연습하기")
            }
        }
    }
}

/** 답하지 않은 문제면 null 이다. 끝난 판을 되살리면 새로 낸 문제가 놓인다. */
private val ArcadeQuestion.missText: String?
    get() = when (this) {
        is ArcadeQuestion.Choice ->
            chosen?.let { "정답: ${question.labelOf(question.answerIndex)}\n고른 답: ${question.labelOf(it)}" }

        is ArcadeQuestion.Grid -> asked.state.takeIf { it.chosenHits.isNotEmpty() }?.missedCellsText
    }

/** 한 번도 맞히지 못했으면 견줄 기록이 없다. */
private val ArcadeRunUiState.bestText: String?
    get() = when {
        isNewBest -> "가장 깊이 내려갔습니다"
        previousBest > 0 -> "최고 기록은 ${previousBest}m입니다"
        else -> null
    }

@Composable
internal fun ArcadeResultActionBar(onClickLeave: () -> Unit, onClickRestart: () -> Unit) {
    BottomActionBar {
        OutlinedButton(
            modifier = Modifier.padding(end = 8.dp).height(BottomActionBarDefaults.buttonHeight),
            shape = BottomActionBarDefaults.buttonShape,
            colors = JellyTubeButtonColors.secondary(),
            border = BorderStroke(1.dp, JellyTubeTheme.colors.overlayContentMuted),
            onClick = onClickLeave,
        ) {
            Text(text = "나가기", maxLines = 1)
        }
        BottomActionButton(modifier = Modifier.weight(1f), text = "한 판 더", onClick = onClickRestart)
    }
}

@Preview
@Composable
private fun ArcadeResultViewPreview() {
    JellyTubeTheme {
        ArcadeResultView(
            data = ArcadeRunUiState.of(ArcadeGame.INTERVAL, hitCount = 12, missCount = 3)
                .copy(
                    previousGrowth = SeaCreatureGrowth(lengthMillimeters = 61),
                    newBadges = listOf(Badge(Achievement.ARCADE_HIT_STREAK, level = 10)),
                ),
            onClickPractice = {},
        )
    }
}

@Preview
@Composable
private fun ResultCardsPreview() {
    JellyTubeTheme { ResultColumn { ResultCards(ArcadeRunUiState.of(ArcadeGame.INTERVAL), onClickPractice = {}) } }
}

@Preview
@Composable
private fun ReachedDepthPreview() {
    JellyTubeTheme { ReachedDepth(data = ArcadeRunUiState.of(ArcadeGame.INTERVAL, hitCount = 12)) }
}

@Preview
@Composable
private fun LastMissCardPreview() {
    JellyTubeTheme { LastMissCard(data = ArcadeRunUiState.of(ArcadeGame.INTERVAL), missText = "정답: 높이 뛰었다\n고른 답: 살짝 뛰었다", onClickPractice = {}) }
}

@Preview
@Composable
private fun ArcadeResultActionBarPreview() {
    JellyTubeTheme { ArcadeResultActionBar(onClickLeave = {}, onClickRestart = {}) }
}
