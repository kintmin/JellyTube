package com.kintmin.presentation.ui.ear_training.pitch_test

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.PitchTestPart
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.layout.SideColumnWidth
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.amountName
import com.kintmin.presentation.ui.ear_training.pitch_test.PitchTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.senseName
import org.koin.compose.viewmodel.koinViewModel

private val KEYBOARD_HEIGHT = 220.dp

/** 더 넓히면 화음을 한 손으로 짚을 수 없다. */
private val KEYBOARD_MAX_WIDTH = 560.dp

@Composable
fun PitchTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<PitchTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(PitchTestIntent.OnStop) }
    PitchTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun PitchTestScreen(
    navigateToBack: () -> Unit,
    data: PitchTestUiState,
    sendIntent: (PitchTestIntent) -> Unit,
) {
    val isSideBySide = isLandscapeWindow()
    val topBar = @Composable {
        DetailTopAppBar(
            title = data.test.amountName,
            overline = data.test.senseName,
            onClickBack = navigateToBack,
            actions = { if (data.gradedCount > 0) ScoreText(data) },
        )
    }
    // 단계마다 글의 길이가 달라, 스크롤해 둔 자리가 다음 단계로 이어지면 제목이 가려진다.
    val statusScrollState = key(data.phase) { rememberScrollState() }
    val status = @Composable { modifier: Modifier ->
        PitchTestStatusView(
            modifier = modifier
                .verticalScroll(statusScrollState)
                .padding(horizontal = screenHorizontalMargin, vertical = 16.dp),
            data = data,
        )
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { if (!isSideBySide) topBar() },
        bottomBar = {
            BottomActionBar {
                BottomActionButton(
                    text = when (data.phase) {
                        Phase.READY -> "문제 듣기"
                        Phase.ANSWERING -> "확인"
                        Phase.GRADED -> "다음 문제"
                    },
                    enabled = data.canProceed,
                    onClick = { sendIntent(PitchTestIntent.OnClickProceed) },
                )
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
        if (isSideBySide) {
            Row(modifier = contentModifier) {
                Column(modifier = Modifier.width(SideColumnWidth).fillMaxHeight()) {
                    topBar()
                    status(Modifier.weight(1f))
                }
                AnswerPane(
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(top = 8.dp),
                    fillsHeight = true,
                    data = data,
                    sendIntent = sendIntent,
                )
            }
        } else {
            Column(modifier = contentModifier) {
                status(Modifier.weight(1f).fillMaxWidth())
                AnswerPane(
                    modifier = Modifier.fillMaxWidth(),
                    fillsHeight = false,
                    data = data,
                    sendIntent = sendIntent,
                )
            }
        }
    }
}

@Composable
private fun ScoreText(data: PitchTestUiState) {
    Text(
        modifier = Modifier
            .padding(end = screenHorizontalMargin)
            .semantics { contentDescription = "${data.gradedCount}문제 중 ${data.correctCount}문제 정답" },
        text = "정답 ${data.correctCount}/${data.gradedCount}",
        style = MaterialTheme.typography.labelLarge,
    )
}

/** 듣기 버튼과 건반. [fillsHeight] 가 아니면 건반의 높이가 정해져 있다. */
@Composable
private fun AnswerPane(
    fillsHeight: Boolean,
    data: PitchTestUiState,
    sendIntent: (PitchTestIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = screenHorizontalMargin),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            data.parts.forEach { part ->
                PartButton(
                    text = part.labelOf(data.test),
                    isSounding = data.sounding?.part == part,
                    onClick = { sendIntent(PitchTestIntent.OnClickListen(part)) },
                )
            }
        }
        PianoAnswerView(
            modifier = Modifier
                .widthIn(max = KEYBOARD_MAX_WIDTH)
                .fillMaxWidth()
                .then(if (fillsHeight) Modifier.weight(1f) else Modifier.height(KEYBOARD_HEIGHT)),
            keyStateOf = data::keyStateOf,
            enabled = data.phase != Phase.READY,
            onClickKey = { sendIntent(PitchTestIntent.OnClickKey(it)) },
        )
    }
}

private fun PitchTestPart.labelOf(test: PitchTest): String = when (this) {
    PitchTestPart.WHOLE -> if (test.isRelative) "도부터 듣기" else "다시 듣기"
    PitchTestPart.QUESTION -> "문제만 듣기"
    PitchTestPart.SOLUTION -> "풀이 듣기"
}

@Composable
private fun PartButton(text: String, isSounding: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { if (isSounding) stateDescription = "재생 중, 누르면 멈춤" },
        colors = JellyTubeButtonColors.secondary(),
        onClick = onClick,
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            imageVector = if (isSounding) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            contentDescription = null,
        )
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}

@Preview
@Composable
private fun PitchTestScreenReadyPreview() {
    JellyTubeTheme {
        PitchTestScreen(
            navigateToBack = {},
            data = PitchTestUiState(PitchQuestion(PitchTest.RELATIVE_NOTE, doMidi = 60, midis = listOf(65))),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun PitchTestScreenGradedPreview() {
    JellyTubeTheme {
        PitchTestScreen(
            navigateToBack = {},
            data = PitchTestUiState(
                question = PitchQuestion(PitchTest.ABSOLUTE_CHORD, doMidi = 60, midis = listOf(62, 65, 69)),
                phase = Phase.GRADED,
                chosenKeys = setOf(2, 5, 8),
                gradedCount = 4,
                correctCount = 3,
            ),
            sendIntent = {},
        )
    }
}
