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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.kintmin.presentation.ui.ear_training.common.MissedSound
import com.kintmin.presentation.ui.ear_training.common.MissedSoundsView
import com.kintmin.presentation.ui.ear_training.common.NewBadgesView
import com.kintmin.presentation.ui.ear_training.common.NotedRow
import com.kintmin.presentation.ui.ear_training.common.previewMissedSounds
import com.kintmin.presentation.ui.ear_training.common.waterAccentContent
import com.kintmin.presentation.ui.ear_training.common.waterAccentFill

private val CARD_MAX_WIDTH = 480.dp

@Composable
internal fun ArcadeResultView(
    data: ArcadeRunUiState,
    onStartGrowing: () -> Unit,
    onClickMissedSound: (MissedSound) -> Unit,
    onClickNote: () -> Unit,
    onClickPractice: (EarLesson) -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentModifier = modifier.padding(horizontal = screenHorizontalMargin)
    val cards = @Composable { ResultCards(data, onStartGrowing, onClickMissedSound, onClickNote, onClickPractice) }
    if (isLandscapeWindow()) {
        Row(modifier = contentModifier, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            ResultColumn(modifier = Modifier.weight(1f)) { ReachedDepth(data = data) }
            ResultColumn(modifier = Modifier.weight(1f)) { cards() }
        }
    } else {
        ResultColumn(modifier = contentModifier) {
            ReachedDepth(modifier = Modifier.padding(bottom = 4.dp), data = data)
            cards()
        }
    }
}

/** 다 들어가면 가운데에 서고, 모자라면 스크롤한다. */
@Composable
private fun ResultColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

@Composable
private fun ResultCards(
    data: ArcadeRunUiState,
    onStartGrowing: () -> Unit,
    onClickMissedSound: (MissedSound) -> Unit,
    onClickNote: () -> Unit,
    onClickPractice: (EarLesson) -> Unit,
) {
    val cardModifier = Modifier.widthIn(max = CARD_MAX_WIDTH).fillMaxWidth()
    val timeline = remember(data.previousGrowth, data.run) { data.growthTimeline }
    if (timeline != null) ArcadeGrowthCard(modifier = cardModifier, timeline = timeline, onStartGrowing = onStartGrowing)
    if (data.newBadges.isNotEmpty()) {
        ResultCard(modifier = cardModifier) { NewBadgesView(modifier = Modifier.padding(20.dp), badges = data.newBadges) }
    }
    if (data.misses.isNotEmpty()) {
        ResultCard(modifier = cardModifier) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MissedSoundsView(
                    title = "이번 판에서 틀린 소리",
                    misses = data.misses.map { it.sounds },
                    playing = data.playingMiss,
                    onClickSound = onClickMissedSound,
                )
                // 오답노트는 견줄 두 소리가 있는 것만 모은다.
                if (data.misses.any { it.lesson.questions.soundKind != null }) {
                    NotedRow { OnWaterButton(text = "풀어 보기", onClick = onClickNote) }
                } else {
                    OnWaterButton(modifier = Modifier.fillMaxWidth(), text = "이 소리 연습하기", onClick = { onClickPractice(data.misses.last().lesson) })
                }
            }
        }
    }
}

@Composable
private fun ResultCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.large,
    color = JellyTubeTheme.colors.overlayScrimSoft,
    contentColor = JellyTubeTheme.colors.overlayContent,
    content = content,
)

@Composable
private fun OnWaterButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) = Button(
    modifier = modifier.heightIn(min = 48.dp),
    colors = ButtonDefaults.buttonColors(containerColor = waterAccentFill, contentColor = waterAccentContent),
    onClick = onClick,
) {
    Text(text)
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

/** 한 번도 맞히지 못했으면 견줄 기록이 없다. */
private val ArcadeRunUiState.bestText: String?
    get() = when {
        isNewBest -> "가장 깊이 내려갔습니다"
        previousBest == run.hitCount && previousBest > 0 -> "최고 기록과 같습니다"
        previousBest > 0 -> "최고 기록까지 ${previousBest - run.hitCount}m"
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

private val previewMissed = ArcadeRunUiState.of(ArcadeGame.INTERVAL)
    .copy(misses = listOf(ArcadeMiss(EarLesson.MELODY_OVER_CHORD, previewMissedSounds)))

@Preview
@Composable
private fun ArcadeResultViewPreview() {
    JellyTubeTheme {
        ArcadeResultView(
            data = ArcadeRunUiState.of(ArcadeGame.INTERVAL, hitCount = 12, missCount = 3)
                .copy(
                    previousGrowth = SeaCreatureGrowth(lengthMillimeters = 61),
                    newBadges = listOf(Badge(Achievement.ARCADE_HIT_STREAK, level = 10)),
                    misses = listOf(ArcadeMiss(EarLesson.INTERVAL_THIRD, previewMissedSounds)),
                ),
            onStartGrowing = {},
            onClickMissedSound = {},
            onClickNote = {},
            onClickPractice = {},
        )
    }
}

@Preview
@Composable
private fun ResultCardsPreview() {
    JellyTubeTheme { ResultColumn { ResultCards(previewMissed, onStartGrowing = {}, onClickMissedSound = {}, onClickNote = {}, onClickPractice = {}) } }
}

@Preview
@Composable
private fun ReachedDepthPreview() {
    JellyTubeTheme { ReachedDepth(data = ArcadeRunUiState.of(ArcadeGame.INTERVAL, hitCount = 12)) }
}

@Preview
@Composable
private fun ResultCardPreview() {
    JellyTubeTheme { ResultCard { Text("이번 판에서 틀린 소리") } }
}

@Preview
@Composable
private fun OnWaterButtonPreview() {
    JellyTubeTheme { OnWaterButton(text = "풀어 보기", onClick = {}) }
}

@Preview
@Composable
private fun ArcadeResultActionBarPreview() {
    JellyTubeTheme { ArcadeResultActionBar(onClickLeave = {}, onClickRestart = {}) }
}
