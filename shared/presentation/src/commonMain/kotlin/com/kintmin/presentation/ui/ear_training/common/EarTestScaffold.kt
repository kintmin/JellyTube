package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.layout.SideColumnWidth
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import kotlin.math.roundToInt

private val KEYBOARD_MAX_HEIGHT = 220.dp

/** 듣기 버튼과 답을 뺀 높이에서 건반이 갖는 몫. 짧은 창에서 건반이 문제의 글을 밀어내지 않게 한다. */
private const val KEYBOARD_HEIGHT_RATIO = 0.6f

/** 더 넓히면 화음을 한 손으로 짚을 수 없다. */
private val KEYBOARD_MAX_WIDTH = 560.dp

/**
 * 듣고 건반으로 답하는 테스트의 틀. 듣기, 확인, 다음 문제가 [onClickProceed] 한 버튼이다. [answer] 는 건반만으로 고른 것이
 * 보이지 않을 때 건반 위에 놓는다.
 */
@Composable
internal fun EarTestScaffold(
    title: String,
    overline: String,
    data: EarTestUiState,
    statusTitle: String,
    statusDescription: String,
    keyStateOf: (Int) -> PianoKeyState,
    onClickBack: () -> Unit,
    onClickProceed: () -> Unit,
    onClickPart: (EarTestPart) -> Unit,
    onClickKey: (Int) -> Unit,
    answer: (@Composable () -> Unit)? = null,
) {
    val isSideBySide = isLandscapeWindow()
    val topBar = @Composable {
        DetailTopAppBar(
            title = title,
            overline = overline,
            onClickBack = onClickBack,
            actions = { if (data.gradedCount > 0) ScoreText(data) },
        )
    }
    // 단계마다 글의 길이가 달라, 스크롤해 둔 자리가 다음 단계로 이어지면 제목이 가려진다.
    val statusScrollState = key(data.phase) { rememberScrollState() }
    val status = @Composable { modifier: Modifier ->
        EarTestStatusView(
            modifier = modifier
                .verticalScroll(statusScrollState)
                .padding(horizontal = screenHorizontalMargin, vertical = 16.dp),
            title = statusTitle,
            description = statusDescription,
            isCorrect = data.isCorrect.takeIf { data.phase == Phase.GRADED },
        )
    }
    val controls = @Composable {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = screenHorizontalMargin).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ListenButtonsView(
                parts = data.parts,
                hasLeadIn = data.hasLeadIn,
                soundingPart = data.sounding?.part,
                onClickPart = onClickPart,
            )
            answer?.invoke()
        }
    }
    val keyboard = @Composable { modifier: Modifier ->
        PianoAnswerView(
            modifier = modifier.padding(horizontal = screenHorizontalMargin).widthIn(max = KEYBOARD_MAX_WIDTH).fillMaxWidth(),
            keyStateOf = keyStateOf,
            enabled = data.phase != Phase.READY,
            onClickKey = onClickKey,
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
                    onClick = onClickProceed,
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
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    controls()
                    keyboard(Modifier.weight(1f))
                }
            }
        } else {
            StackedPanes(
                modifier = contentModifier,
                status = { status(Modifier.fillMaxSize()) },
                controls = controls,
                keyboard = { keyboard(Modifier.fillMaxHeight()) },
            )
        }
    }
}

/** [controls] 를 뺀 높이를 [keyboard] 와 [status] 가 나눈다. */
@Composable
private fun StackedPanes(
    status: @Composable () -> Unit,
    controls: @Composable () -> Unit,
    keyboard: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(status, controls, keyboard), modifier = modifier) { (statusPart, controlsPart, keyboardPart), constraints ->
        val width = constraints.maxWidth
        val controlsPane = controlsPart.single().measure(Constraints(minWidth = width, maxWidth = width, maxHeight = constraints.maxHeight))
        val left = constraints.maxHeight - controlsPane.height
        val keyboardHeight = (left * KEYBOARD_HEIGHT_RATIO).roundToInt().coerceAtMost(KEYBOARD_MAX_HEIGHT.roundToPx())
        val keyboardPane = keyboardPart.single().measure(Constraints(maxWidth = width, minHeight = keyboardHeight, maxHeight = keyboardHeight))
        val statusPane = statusPart.single().measure(Constraints.fixed(width, left - keyboardHeight))
        layout(width, constraints.maxHeight) {
            statusPane.place(0, 0)
            controlsPane.place(0, statusPane.height)
            keyboardPane.place((width - keyboardPane.width) / 2, statusPane.height + controlsPane.height)
        }
    }
}

@Composable
private fun ScoreText(data: EarTestUiState) {
    Text(
        modifier = Modifier
            .padding(end = screenHorizontalMargin)
            .semantics { contentDescription = "${data.gradedCount}문제 중 ${data.correctCount}문제 정답" },
        text = "정답 ${data.correctCount}/${data.gradedCount}",
        style = MaterialTheme.typography.labelLarge,
    )
}
