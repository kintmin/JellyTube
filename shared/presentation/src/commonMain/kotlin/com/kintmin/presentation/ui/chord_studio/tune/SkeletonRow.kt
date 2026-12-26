package com.kintmin.presentation.ui.chord_studio.tune

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeIconButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin

/** 고른 마디 [barName] 의 뼈대 음을 화음의 바로 옆 음으로 하나씩 옮긴다. */
@Composable
internal fun SkeletonRow(
    barName: String,
    noteName: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (steps: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = barName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "뼈대 음 $noteName",
                style = MaterialTheme.typography.bodySmall,
                color = JellyTubeTheme.colors.contentMuted,
            )
        }
        FilledTonalIconButton(
            onClick = { onMove(1) },
            enabled = canMoveUp,
            colors = JellyTubeIconButtonColors.tonalStep(),
        ) {
            Icon(imageVector = Icons.Rounded.KeyboardArrowUp, contentDescription = "뼈대 음 올리기")
        }
        FilledTonalIconButton(
            onClick = { onMove(-1) },
            enabled = canMoveDown,
            colors = JellyTubeIconButtonColors.tonalStep(),
        ) {
            Icon(imageVector = Icons.Rounded.KeyboardArrowDown, contentDescription = "뼈대 음 내리기")
        }
    }
}

@Preview
@Composable
private fun SkeletonRowPreview() {
    JellyTubeTheme {
        SkeletonRow(
            barName = "2마디, F",
            noteName = "라",
            canMoveUp = true,
            canMoveDown = false,
            onMove = {},
        )
    }
}
