package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

/** 문제가 울리는 차례. [current] 는 지금 울리는 자리다. */
internal data class ListeningSteps(val labels: List<String>, val current: Int?)

@Composable
internal fun ListeningStepsView(steps: ListeningSteps, modifier: Modifier = Modifier) {
    FlowRow(
        // 읽어 주면 들을 소리와 겹친다.
        modifier = modifier.clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        steps.labels.forEachIndexed { index, label -> StepLabel(text = label, isSounding = index == steps.current) }
    }
}

/** 고른 답의 테두리와 헷갈리지 않게 색을 뒤집어 알린다. */
@Composable
private fun StepLabel(text: String, isSounding: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = if (isSounding) colorScheme.onSurface else colorScheme.background,
        contentColor = if (isSounding) colorScheme.surface else JellyTubeTheme.colors.contentSubtle,
        border = BorderStroke(1.dp, if (isSounding) colorScheme.onSurface else colorScheme.outline),
    ) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** 지금 울리는 보기나 칸의 귀퉁이에 얹는 표시. */
@Composable
internal fun SoundingBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.clearAndSetSemantics {},
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.onSurface,
        contentColor = MaterialTheme.colorScheme.surface,
    ) {
        Icon(modifier = Modifier.padding(1.dp).size(14.dp), imageVector = Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
    }
}

/** 지금 울리는 칸의 테두리. 칸의 크기는 그대로다. */
@Composable
internal fun Modifier.soundingOutline(isSounding: Boolean): Modifier =
    if (isSounding) border(3.dp, MaterialTheme.colorScheme.onSurface, MaterialTheme.shapes.extraSmall) else this

@Preview
@Composable
private fun ListeningStepsViewPreview() {
    JellyTubeTheme { ListeningStepsView(ListeningSteps(listOf("준비 화음", "도", "1", "2", "3", "끝"), current = 1)) }
}

@Preview
@Composable
private fun SoundingBadgePreview() {
    JellyTubeTheme { SoundingBadge() }
}
