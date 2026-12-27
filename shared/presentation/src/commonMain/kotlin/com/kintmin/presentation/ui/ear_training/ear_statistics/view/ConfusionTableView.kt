package com.kintmin.presentation.ui.ear_training.ear_statistics.view

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarStatistics
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.model.SoundStatistics
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.presentation.ui.ear_training.ear_statistics.spokenTextIn
import com.kintmin.presentation.ui.ear_training.lesson.sounds
import com.kintmin.presentation.ui.ear_training.training.nameOf

private val CELL_SIZE = 36.dp
private val CELL_GAP = 2.dp

/** 줄마다 정답 하나를 놓고, 그것을 무엇으로 몇 번 들었는지 칸에 적는다. 옆으로 넘겨도 줄의 이름은 남는다. */
@Composable
internal fun ConfusionTableView(statistics: EarStatistics, modifier: Modifier = Modifier) {
    val questions = statistics.kind.questions
    val columns = questions.choiceNames.orEmpty().filter { name -> statistics.sounds.any { name == it.answer || name in it.chosenCounts } }
    val cellSize = CELL_SIZE * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row {
            Column(
                modifier = Modifier.width(IntrinsicSize.Max).padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(CELL_GAP),
            ) {
                Spacer(Modifier.height(cellSize))
                statistics.sounds.forEach { sound ->
                    Box(
                        modifier = Modifier
                            .height(cellSize)
                            .clearAndSetSemantics { contentDescription = sound.spokenTextIn(questions) },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(text = questions.nameOf(sound.answer), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
            Column(
                modifier = Modifier.horizontalScroll(rememberScrollState()).clearAndSetSemantics {},
                verticalArrangement = Arrangement.spacedBy(CELL_GAP),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(CELL_GAP)) {
                    columns.forEach { ColumnName(modifier = Modifier.size(cellSize), name = questions.nameOf(it)) }
                }
                statistics.sounds.forEach { sound ->
                    Row(horizontalArrangement = Arrangement.spacedBy(CELL_GAP)) {
                        columns.forEach { chosen -> CountCell(modifier = Modifier.size(cellSize), sound = sound, chosen = chosen) }
                    }
                }
            }
        }
        Text(
            text = "줄은 정답, 칸은 고른 답입니다. 맞힌 칸은 푸르게, 잘못 들은 칸은 붉게 칠했고, 같은 줄에서 많이 고른 칸일수록 짙습니다.",
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.contentMuted,
        )
    }
}

/** 좁은 칸에서 낱말 가운데가 끊기지 않게 나눈다. */
private val NAME_BREAK = Regex(" |(?=(화음|마침|박자|\\d도)$)")

/** 이만큼 짧은 이름은 나누지 않아도 칸에 들어간다. */
private const val ONE_LINE_NAME_LENGTH = 3

@Composable
private fun ColumnName(name: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        Text(
            text = if (name.length <= ONE_LINE_NAME_LENGTH) name else name.replace(NAME_BREAK, "\n"),
            style = MaterialTheme.typography.labelSmall,
            color = JellyTubeTheme.colors.contentSubtle,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CountCell(sound: SoundStatistics, chosen: String, modifier: Modifier = Modifier) {
    val count = sound.chosenCounts[chosen] ?: 0
    val color = if (chosen == sound.answer) MaterialTheme.colorScheme.tertiary else JellyTubeTheme.colors.destructiveContent
    val share = count.toFloat() / sound.chosenCounts.values.sum()
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(if (count == 0) MaterialTheme.colorScheme.surface else color.copy(alpha = cellAlphaOf(share))),
        contentAlignment = Alignment.Center,
    ) {
        if (count > 0) Text(text = "$count", style = MaterialTheme.typography.labelMedium)
    }
}

@Preview
@Composable
private fun ConfusionTableViewPreview() {
    JellyTubeTheme {
        ConfusionTableView(
            EarStatistics(
                kind = SoundKind.CHORD_KIND,
                sounds = listOf(
                    SoundStatistics("MAJOR", mapOf("MAJOR" to 30, "DOMINANT_7" to 4), 2_100),
                    SoundStatistics("MINOR", mapOf("MINOR" to 28), 2_400),
                    SoundStatistics("DOMINANT_7", mapOf("DOMINANT_7" to 9, "MAJOR" to 11), 5_300),
                ),
                weeks = emptyList(),
            ),
        )
    }
}

@Preview
@Composable
private fun ColumnNamePreview() {
    JellyTubeTheme { ColumnName(modifier = Modifier.size(CELL_SIZE), name = "완전5도") }
}

@Preview
@Composable
private fun CountCellPreview() {
    JellyTubeTheme {
        CountCell(modifier = Modifier.size(CELL_SIZE), sound = SoundStatistics("MAJOR", mapOf("MAJOR" to 30), 2_100), chosen = "MAJOR")
    }
}
