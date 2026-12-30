package com.kintmin.presentation.ui.ear_training.common.question

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.presentation.ui.ear_training.common.BeatNumberText
import com.kintmin.presentation.ui.ear_training.common.BeatPulseView
import com.kintmin.presentation.ui.ear_training.common.CHOICES_MAX_HEIGHT_RATIO
import com.kintmin.presentation.ui.ear_training.common.CountdownView
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase

/** 여덟 줄이 들어가야 해서 다른 보기보다 높이를 더 쓴다. 시작하기 전에는 찍지 않으므로 안내 글에 양보한다. */
private const val GRID_MAX_HEIGHT_RATIO = 0.75f

/**
 * 문제 하나를 듣고 답하는 화면의 틀. [statusDescriptionOf] 는 화면 낭독기가 읽을 글인지를 받는다. [parts] 는 다시 들을 수 있는
 * 것이고, [listensLeft] 는 듣는 횟수에 제한이 있을 때 남은 횟수다.
 */
@Composable
internal fun AskedQuestionScaffold(
    asked: AskedQuestion,
    title: String,
    overline: String,
    statusDescriptionOf: (isSpoken: Boolean) -> String,
    onClickBack: () -> Unit,
    onClickProceed: () -> Unit,
    onClickPart: (EarTestPart) -> Unit,
    onAnswer: (AnswerIntent) -> Unit,
    belowTopBar: @Composable () -> Unit,
    statusTitle: String = asked.statusTitle,
    proceedText: String? = null,
    parts: List<EarTestPart> = asked.state.parts,
    listensLeft: Int? = null,
) {
    val isGridShown = asked is AskedQuestion.Dictation && asked.state.phase != Phase.READY
    Box {
        EarTestScaffold(
            title = title,
            overline = overline,
            data = asked.state,
            statusTitle = statusTitle,
            statusDescription = statusDescriptionOf(false),
            spokenStatusDescription = statusDescriptionOf(true),
            onClickBack = onClickBack,
            onClickProceed = onClickProceed,
            onClickPart = onClickPart,
            choices = { modifier -> AnswerInputView(modifier = modifier, asked = asked, onAnswer = onAnswer) },
            aboveChoices = { AnswerSummaryView(asked = asked, onAnswer = onAnswer) },
            steps = asked.steps,
            choicesMaxHeightRatio = if (isGridShown) GRID_MAX_HEIGHT_RATIO else CHOICES_MAX_HEIGHT_RATIO,
            proceedText = proceedText,
            belowTopBar = belowTopBar,
            parts = parts,
            listensLeft = listensLeft,
        )
        CountdownView(modifier = Modifier.align(Alignment.Center), countdown = asked.state.sounding?.countdown)
        BeatPulseView(
            // 읽어 주면 들을 소리와 겹친다.
            modifier = Modifier.align(Alignment.Center).clearAndSetSemantics {},
            beat = asked.state.sounding?.countedBeat,
        ) { BeatNumberText(text = "${it.number}", isEmphasized = it.isStrong) }
    }
}

@Preview
@Composable
private fun AskedQuestionScaffoldPreview() {
    JellyTubeTheme {
        AskedQuestionScaffold(
            asked = nextAskedQuestion(EarLesson.INTERVAL_FIFTH.questions, previous = null).updated(phase = Phase.ANSWERING),
            title = "완전5도 더하기",
            overline = "연습",
            statusDescriptionOf = { "보기를 고르고 확인을 누르세요." },
            onClickBack = {},
            onClickProceed = {},
            onClickPart = {},
            onAnswer = {},
            belowTopBar = {},
            listensLeft = 1,
        )
    }
}
