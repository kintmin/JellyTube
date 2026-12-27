package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.color.DISABLED_CONTENT_ALPHA

private val CHOICE_GAP = 8.dp
private val CHOICE_MIN_HEIGHT = 48.dp

/** [spoken] 은 화면 낭독기가 [name] 대신 읽는 이름이다. */
internal data class ChoiceText(val name: String, val detail: String, val spoken: String = name)

/**
 * 이름으로 답을 고르는 보기. 한 칸이 [minChoiceWidth] 보다 좁아지지 않는 만큼 한 줄에 놓는다. [soundingChoice] 는 지금 울리는 보기다.
 * [fillsLastRow] 가 아니면 마지막 줄이 비더라도 줄의 수를 줄인다. [marksSoundInline] 이면 울리는 표시를 맞고 틀린 표시의 자리에 놓아,
 * 좁은 칸에서도 이름을 가리지 않는다.
 */
@Composable
internal fun <T> AnswerChoicesView(
    choices: List<T>,
    textOf: (T) -> ChoiceText,
    minChoiceWidth: Dp,
    enabled: Boolean,
    onClickChoice: (T) -> Unit,
    modifier: Modifier = Modifier,
    markOf: (T) -> AnswerMark = { AnswerMark.IDLE },
    soundingChoice: T? = null,
    fillsLastRow: Boolean = true,
    marksSoundInline: Boolean = false,
) {
    BoxWithConstraints(modifier = modifier.alpha(if (enabled) 1f else DISABLED_CONTENT_ALPHA)) {
        val minWidth = minChoiceWidth * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val fitting = ((maxWidth + CHOICE_GAP) / (minWidth + CHOICE_GAP)).toInt().coerceIn(1, choices.size)
        // 마지막 줄까지 꽉 차는 수가 있으면 그쪽이 고르기 쉽다.
        val columns = (fitting downTo 2).firstOrNull { choices.size % it == 0 }.takeIf { fillsLastRow } ?: fitting
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(CHOICE_GAP),
        ) {
            choices.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(CHOICE_GAP),
                ) {
                    row.forEach { choice ->
                        AnswerChoiceView(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            isSounding = choice == soundingChoice,
                            marksSoundInline = marksSoundInline,
                            text = textOf(choice),
                            mark = markOf(choice),
                            enabled = enabled,
                            onClick = { onClickChoice(choice) },
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun AnswerChoiceView(
    text: ChoiceText,
    mark: AnswerMark,
    isSounding: Boolean,
    marksSoundInline: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val border = when (mark) {
        AnswerMark.CHOSEN, AnswerMark.HIT, AnswerMark.MISSED -> BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
        AnswerMark.WRONG -> BorderStroke(2.dp, JellyTubeTheme.colors.destructiveContent)
        AnswerMark.IDLE, AnswerMark.EXCLUDED -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }
    Surface(
        modifier = modifier.semantics {
            contentDescription = "${text.spoken}, ${text.detail}"
            selected = mark == AnswerMark.CHOSEN || mark == AnswerMark.HIT || mark == AnswerMark.WRONG
            when (mark) {
                AnswerMark.HIT -> stateDescription = "맞힌 답"
                AnswerMark.MISSED -> stateDescription = "놓친 정답"
                AnswerMark.WRONG -> stateDescription = "틀린 답"
                AnswerMark.IDLE, AnswerMark.CHOSEN, AnswerMark.EXCLUDED -> Unit
            }
        },
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = border,
        onClick = onClick,
    ) {
        val hasMark = mark == AnswerMark.HIT || mark == AnswerMark.MISSED || mark == AnswerMark.WRONG
        val soundsOnMark = isSounding && hasMark && marksSoundInline
        if (isSounding && !soundsOnMark) Box(contentAlignment = Alignment.TopEnd) { SoundingBadge(Modifier.padding(6.dp)) }
        Column(
            modifier = Modifier
                .heightIn(min = CHOICE_MIN_HEIGHT)
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .clearAndSetSemantics {},
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (soundsOnMark) {
                    SoundingBadge(Modifier.padding(1.dp))
                } else if (hasMark) {
                    val isWrong = mark == AnswerMark.WRONG
                    Icon(
                        modifier = Modifier.size(18.dp),
                        imageVector = if (isWrong) Icons.Rounded.Close else Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (isWrong) JellyTubeTheme.colors.destructiveContent else MaterialTheme.colorScheme.tertiary,
                    )
                }
                Text(text = text.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            }
            Text(
                text = text.detail,
                style = MaterialTheme.typography.labelMedium,
                color = JellyTubeTheme.colors.contentSubtle,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview
@Composable
private fun AnswerChoicesViewPreview() {
    JellyTubeTheme {
        AnswerChoicesView(
            choices = listOf(
                "장3화음" to AnswerMark.WRONG,
                "단3화음" to AnswerMark.MISSED,
                "감3화음" to AnswerMark.IDLE,
            ),
            textOf = { (name, _) -> ChoiceText(name, detail = "환하고 편안한") },
            minChoiceWidth = 132.dp,
            enabled = true,
            onClickChoice = {},
            markOf = { (_, mark) -> mark },
        )
    }
}
