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
import androidx.compose.ui.layout.layout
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

/** 듣기 버튼과 답을 뺀 높이에서 답을 고르는 자리가 가질 수 있는 몫. 짧은 창에서 문제의 글을 밀어내지 않게 한다. */
internal const val CHOICES_MAX_HEIGHT_RATIO = 0.6f

/** 더 넓히면 화음을 한 손으로 짚을 수 없다. */
private val CHOICES_MAX_WIDTH = 560.dp

/**
 * 듣고 답하는 테스트의 틀. 듣기, 확인, 다음 문제가 [onClickProceed] 한 버튼이다. [choices] 는 답을 고르는 건반이나 보기이고,
 * [aboveChoices] 는 고른 차례처럼 그것만으로 보이지 않는 것이다. [steps] 는 문제가 울리는 차례다. [proceedText] 를 주면 그 버튼에
 * 단계에 맞는 글 대신 적는다. [parts] 는 다시 들을 수 있는 것이고, [listensLeft] 는 듣는 횟수에 제한이 있을 때 남은 횟수다.
 */
@Composable
internal fun EarTestScaffold(
    title: String,
    overline: String,
    data: EarTestUiState,
    statusTitle: String,
    statusDescription: String,
    onClickBack: () -> Unit,
    onClickProceed: () -> Unit,
    onClickPart: (EarTestPart) -> Unit,
    choices: @Composable (Modifier) -> Unit,
    aboveChoices: (@Composable () -> Unit)? = null,
    steps: ListeningSteps? = null,
    spokenStatusDescription: String = statusDescription,
    choicesMaxHeightRatio: Float = CHOICES_MAX_HEIGHT_RATIO,
    proceedText: String? = null,
    belowTopBar: (@Composable () -> Unit)? = null,
    parts: List<EarTestPart> = data.parts,
    listensLeft: Int? = null,
) {
    val isSideBySide = isLandscapeWindow()
    val topBar = @Composable {
        Column {
            DetailTopAppBar(
                title = title,
                overline = overline,
                onClickBack = onClickBack,
                actions = { if (data.gradedCount > 0) ScoreText(data) },
            )
            belowTopBar?.invoke()
        }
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
            spokenDescription = spokenStatusDescription,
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
                parts = parts,
                leadInTonality = data.leadInTonality,
                soundingPart = data.sounding?.part,
                onClickPart = onClickPart,
                listensLeft = listensLeft,
            )
            if (steps != null && data.phase != Phase.READY) ListeningStepsView(steps)
            aboveChoices?.invoke()
        }
    }
    val choicesPane = @Composable { modifier: Modifier ->
        choices(modifier.padding(horizontal = screenHorizontalMargin).widthIn(max = CHOICES_MAX_WIDTH).fillMaxWidth())
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { if (!isSideBySide) topBar() },
        bottomBar = {
            BottomActionBar {
                BottomActionButton(
                    text = proceedText ?: when (data.phase) {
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
                    choicesPane(Modifier.weight(1f))
                }
            }
        } else {
            StackedPanes(
                modifier = contentModifier,
                status = { status(Modifier.fillMaxSize()) },
                controls = controls,
                choices = { choicesPane(Modifier) },
                choicesMaxHeightRatio = choicesMaxHeightRatio,
            )
        }
    }
}

/** [controls] 를 뺀 높이를 [choices] 와 [status] 가 나눈다. */
@Composable
private fun StackedPanes(
    status: @Composable () -> Unit,
    controls: @Composable () -> Unit,
    choices: @Composable () -> Unit,
    choicesMaxHeightRatio: Float,
    modifier: Modifier = Modifier,
) {
    Layout(contents = listOf(status, controls, choices), modifier = modifier) { (statusPart, controlsPart, choicesPart), constraints ->
        val width = constraints.maxWidth
        val controlsPane = controlsPart.single().measure(Constraints(minWidth = width, maxWidth = width, maxHeight = constraints.maxHeight))
        val left = constraints.maxHeight - controlsPane.height
        val choicesMaxHeight = (left * choicesMaxHeightRatio).roundToInt()
        val choicesPane = choicesPart.single().measure(Constraints(maxWidth = width, maxHeight = choicesMaxHeight))
        val statusPane = statusPart.single().measure(Constraints.fixed(width, left - choicesPane.height))
        layout(width, constraints.maxHeight) {
            statusPane.place(0, 0)
            controlsPane.place(0, statusPane.height)
            choicesPane.place((width - choicesPane.width) / 2, statusPane.height + controlsPane.height)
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
