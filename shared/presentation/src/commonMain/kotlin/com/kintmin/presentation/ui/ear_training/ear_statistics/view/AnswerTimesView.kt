package com.kintmin.presentation.ui.ear_training.ear_statistics.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarStatistics
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.model.SoundStatistics
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.presentation.ui.ear_training.ear_statistics.elapsedText
import com.kintmin.presentation.ui.ear_training.training.nameOf

private val ROW_HEIGHT = 28.dp
private val BAR_HEIGHT = 12.dp

/** 소리마다 답하는 데 걸린 시간. 오래 걸린 것부터 놓는다. */
@Composable
internal fun AnswerTimesView(statistics: EarStatistics, modifier: Modifier = Modifier) {
    val sounds = statistics.sounds.sortedByDescending { it.medianElapsedMillis }
    val longestMillis = sounds.first().medianElapsedMillis.coerceAtLeast(1)
    val rowHeight = ROW_HEIGHT * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Row(modifier = modifier) {
        Column(modifier = Modifier.width(IntrinsicSize.Max).padding(end = 12.dp)) {
            sounds.forEach { sound ->
                val name = statistics.kind.questions.nameOf(sound.answer)
                Box(
                    modifier = Modifier
                        .height(rowHeight)
                        .clearAndSetSemantics { contentDescription = "$name ${sound.elapsedText}" },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(text = name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
        Column(modifier = Modifier.weight(1f).clearAndSetSemantics {}) {
            sounds.forEach { sound ->
                TimeBar(
                    modifier = Modifier.height(rowHeight),
                    fraction = sound.medianElapsedMillis.toFloat() / longestMillis,
                    text = sound.elapsedText,
                )
            }
        }
    }
}

@Composable
private fun TimeBar(fraction: Float, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(BAR_HEIGHT)
                    .clip(MaterialTheme.shapes.extraSmall.copy(topStart = CornerSize(0), bottomStart = CornerSize(0)))
                    .background(JellyTubeTheme.colors.accentContent),
            )
        }
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = JellyTubeTheme.colors.contentSubtle)
    }
}

@Preview
@Composable
private fun AnswerTimesViewPreview() {
    JellyTubeTheme {
        AnswerTimesView(
            EarStatistics(
                kind = SoundKind.INTERVAL,
                sounds = listOf(
                    SoundStatistics("PERFECT_FOURTH", mapOf("PERFECT_FOURTH" to 15), 4_800),
                    SoundStatistics("OCTAVE", mapOf("OCTAVE" to 15), 1_900),
                ),
                weeks = emptyList(),
            ),
        )
    }
}

@Preview
@Composable
private fun TimeBarPreview() {
    JellyTubeTheme { TimeBar(fraction = .6f, text = "2.9초") }
}
