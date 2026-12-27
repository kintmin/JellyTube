package com.kintmin.presentation.ui.ear_training.wrong_answer_note

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.DAYS_TO_SOLVE_PAIR
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.presentation.component.core.card.CardGrid
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.ui.ear_training.common.SoundCard
import com.kintmin.presentation.ui.ear_training.training.choiceTexts
import com.kintmin.presentation.ui.ear_training.training.pairTitleOf
import org.koin.compose.viewmodel.koinViewModel

private val SOUND_MIN_WIDTH = 132.dp

@Composable
fun WrongAnswerNoteScreen(navigateToBack: () -> Unit, navigateToRun: (TrainingTask) -> Unit) {
    val viewModel = koinViewModel<WrongAnswerNoteViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(WrongAnswerNoteIntent.OnStop) }
    WrongAnswerNoteScreen(
        navigateToBack = navigateToBack,
        navigateToRun = {
            viewModel.sendIntent(WrongAnswerNoteIntent.OnStop)
            navigateToRun(it)
        },
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun WrongAnswerNoteScreen(
    navigateToBack: () -> Unit,
    navigateToRun: (TrainingTask) -> Unit,
    data: WrongAnswerNoteUiState,
    sendIntent: (WrongAnswerNoteIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "오답노트", onClickBack = navigateToBack) },
    ) { innerPadding ->
        val pairs = data.pairs ?: return@Scaffold
        if (pairs.isEmpty()) {
            EmptyStateView(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                icon = Icons.Rounded.EditNote,
                title = "비어 있습니다",
                description = "서로 헷갈린 소리가 여기 모입니다.",
            )
            return@Scaffold
        }
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
            ),
            contentPadding = PaddingValues(
                start = screenHorizontalMargin,
                top = 8.dp,
                end = screenHorizontalMargin,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            item(key = "guide") {
                Text(
                    modifier = Modifier.padding(bottom = 20.dp),
                    text = "서로 헷갈린 두 소리입니다. 서로 다른 날 ${DAYS_TO_SOLVE_PAIR}번 맞히면 노트에서 빠집니다.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JellyTubeTheme.colors.contentMuted,
                )
            }
            itemsIndexed(items = pairs, key = { _, pair -> "${pair.lesson} ${pair.choices}" }) { index, pair ->
                if (index > 0) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
                ConfusedPairItem(
                    pair = pair,
                    playingChoice = data.playingChoice.takeIf { data.playingPair == pair },
                    onClickSound = { sendIntent(WrongAnswerNoteIntent.OnClickSound(pair, it)) },
                    onClickSolve = { navigateToRun(TrainingTask.Pair(pair.lesson, pair.choices)) },
                )
            }
        }
    }
}

@Composable
private fun ConfusedPairItem(pair: ConfusedPair, playingChoice: Int?, onClickSound: (Int) -> Unit, onClickSolve: () -> Unit) {
    val questions = pair.lesson.questions
    val texts = pair.choices.map { questions.choiceTexts[questions.choiceNames.orEmpty().indexOf(it)] }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                modifier = Modifier.semantics { heading() },
                text = pair.lesson.pairTitleOf(pair.choices),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(text = pair.missText, style = MaterialTheme.typography.bodyMedium, color = JellyTubeTheme.colors.contentMuted)
        }
        CardGrid(items = texts.withIndex().toList(), minCardWidth = SOUND_MIN_WIDTH) { (index, text), modifier ->
            SoundCard(modifier = modifier, text = text, isSounding = index == playingChoice, onClick = { onClickSound(index) })
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                modifier = Modifier.weight(1f),
                text = "맞힌 날 ${pair.solvedDayCount}/$DAYS_TO_SOLVE_PAIR",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(modifier = Modifier.heightIn(min = 48.dp), colors = JellyTubeButtonColors.secondary(), onClick = onClickSolve) {
                Text("${TrainingRun.SHORT_RUN_COUNT}문제 풀기")
            }
        }
    }
}

private val previewPair = ConfusedPair(
    lesson = EarLesson.INTERVAL_THIRD,
    choices = listOf(EarInterval.MINOR_THIRD.name, EarInterval.MAJOR_THIRD.name),
    missCounts = mapOf(EarInterval.MAJOR_THIRD.name to 3, EarInterval.MINOR_THIRD.name to 1),
    solvedDayCount = 1,
    lastMissedAtMillis = 0,
)

@Preview
@Composable
private fun WrongAnswerNoteScreenPreview() {
    JellyTubeTheme {
        WrongAnswerNoteScreen(
            navigateToBack = {},
            navigateToRun = {},
            data = WrongAnswerNoteUiState(pairs = listOf(previewPair), playingPair = previewPair, playingChoice = 1),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun ConfusedPairItemPreview() {
    JellyTubeTheme { ConfusedPairItem(pair = previewPair, playingChoice = null, onClickSound = {}, onClickSolve = {}) }
}
