package com.kintmin.presentation.ui.ear_training.wrong_answer_note

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.model.WrongAnswerNote
import com.kintmin.domain.ear_training.rule.DAYS_TO_SOLVE_PAIR
import com.kintmin.presentation.component.core.card.CardRowGroup
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.ui.ear_training.common.StatisticsRow
import com.kintmin.presentation.ui.ear_training.wrong_answer_note.view.NotedPairView
import com.kintmin.presentation.ui.ear_training.wrong_answer_note.view.previewNotedPair
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun WrongAnswerNoteScreen(navigateToBack: () -> Unit, navigateToRun: (TrainingTask) -> Unit, navigateToStatistics: () -> Unit) {
    val viewModel = koinViewModel<WrongAnswerNoteViewModel>()
    // 가려진 동안 날이 바뀌면 오늘 맞힌 짝이 달라진다. 다시 보일 때 새로 읽게 한다.
    val data by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(WrongAnswerNoteIntent.OnStop) }
    WrongAnswerNoteScreen(
        navigateToBack = navigateToBack,
        navigateToRun = {
            viewModel.sendIntent(WrongAnswerNoteIntent.OnStop)
            navigateToRun(it)
        },
        navigateToStatistics = navigateToStatistics,
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun WrongAnswerNoteScreen(
    navigateToBack: () -> Unit,
    navigateToRun: (TrainingTask) -> Unit,
    navigateToStatistics: () -> Unit,
    data: WrongAnswerNoteUiState,
    sendIntent: (WrongAnswerNoteIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "오답노트", onClickBack = navigateToBack) },
    ) { innerPadding ->
        val note = data.note ?: return@Scaffold
        if (note.pairs.isEmpty()) {
            EmptyStateView(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                icon = Icons.Rounded.EditNote,
                title = "비어 있습니다",
                description = if (note.solvedPairCount > 0) "헷갈린 ${note.solvedPairCount}짝을 모두 뺐습니다." else "서로 헷갈린 소리가 여기 모입니다.",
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
            item(key = "guide") { NoteGuide(modifier = Modifier.padding(bottom = 20.dp), note = note) }
            itemsIndexed(items = note.pairs, key = { _, noted -> noted.pair.run { "$lesson $choices" } }) { index, noted ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 20.dp))
                NotedPairView(
                    noted = noted,
                    playingChoice = data.playingChoice.takeIf { data.playingPair == noted.pair },
                    onClickSound = { sendIntent(WrongAnswerNoteIntent.OnClickSound(noted.pair, it)) },
                    onClickSolve = { navigateToRun(TrainingTask.Pair(noted.pair.lesson, noted.pair.choices)) },
                )
            }
            item(key = "statistics") {
                Spacer(Modifier.height(28.dp))
                CardRowGroup { StatisticsRow(onClick = navigateToStatistics) }
            }
        }
    }
}

@Composable
private fun NoteGuide(note: WrongAnswerNote, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (note.solvedPairCount > 0) {
            Text(
                text = "${note.pairs.size + note.solvedPairCount}짝 중 ${note.solvedPairCount}짝을 뺐습니다",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Text(
            text = "서로 헷갈린 두 소리입니다. 서로 다른 날 ${DAYS_TO_SOLVE_PAIR}번 맞히면 노트에서 빠집니다.",
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.contentMuted,
        )
    }
}

@Preview
@Composable
private fun WrongAnswerNoteScreenPreview() {
    JellyTubeTheme {
        WrongAnswerNoteScreen(
            navigateToBack = {},
            navigateToRun = {},
            navigateToStatistics = {},
            data = WrongAnswerNoteUiState(
                note = WrongAnswerNote(pairs = listOf(previewNotedPair), solvedPairCount = 1),
                playingPair = previewNotedPair.pair,
                playingChoice = 1,
            ),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun NoteGuidePreview() {
    JellyTubeTheme { NoteGuide(note = WrongAnswerNote(pairs = listOf(previewNotedPair), solvedPairCount = 1)) }
}
