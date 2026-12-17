package com.kintmin.presentation.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

/** 기능 이름 옆에 붙는 '실험' 표시. */
@Composable
fun ExperimentalTag(modifier: Modifier = Modifier) {
    Text(
        modifier = modifier
            .border(1.dp, JellyTubeTheme.colors.accentMid, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        text = "실험",
        style = MaterialTheme.typography.labelMedium,
        color = JellyTubeTheme.colors.accentMid,
    )
}

@Preview
@Composable
private fun ExperimentalTagPreview() {
    JellyTubeTheme {
        ExperimentalTag()
    }
}
