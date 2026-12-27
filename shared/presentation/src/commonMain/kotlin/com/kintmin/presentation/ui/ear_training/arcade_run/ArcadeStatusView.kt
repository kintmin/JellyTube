package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunUiState.Phase

/** 지금 무엇을 할 차례인지, 답했으면 어떻게 됐는지. */
@Composable
internal fun ArcadeStatusView(data: ArcadeRunUiState, modifier: Modifier = Modifier) {
    // 문제를 들려주는 동안에 바뀌는 글까지 읽으면 들을 소리와 겹친다.
    val announced = if (data.phase == Phase.ASKING) Modifier else Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (data.phase == Phase.GRADED) {
                Icon(
                    modifier = Modifier.size(28.dp),
                    imageVector = if (data.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                    contentDescription = null,
                )
            }
            Text(
                modifier = announced,
                text = data.statusTitle,
                style = MaterialTheme.typography.titleLarge.copy(lineBreak = LineBreak.Heading),
                textAlign = TextAlign.Center,
            )
        }
        Text(
            modifier = announced,
            text = data.statusDescription,
            style = MaterialTheme.typography.bodyLarge,
            color = JellyTubeTheme.colors.overlayContentSecondary,
            textAlign = TextAlign.Center,
            // 단계마다 줄 수가 달라도 위의 그림이 덜 움직인다.
            minLines = 2,
        )
    }
}

@Preview
@Composable
private fun ArcadeStatusViewPreview() {
    JellyTubeTheme { ArcadeStatusView(data = ArcadeRunUiState.of(game = null)) }
}
