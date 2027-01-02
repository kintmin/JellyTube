package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.ArcadeGame

@Composable
internal fun ReachedDepth(data: ArcadeRunUiState, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        DepthText(
            depth = data.run.hitCount,
            style = MaterialTheme.typography.displayLarge,
            unitStyle = MaterialTheme.typography.headlineMedium,
        )
        data.bestText?.let { Text(text = it, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
    }
}

/** 한 번도 맞히지 못했으면 견줄 기록이 없다. */
private val ArcadeRunUiState.bestText: String?
    get() = when {
        isNewBest -> "가장 깊이 내려갔습니다"
        previousBest == run.hitCount && previousBest > 0 -> "최고 기록과 같습니다"
        previousBest > 0 -> "최고 기록까지 ${previousBest - run.hitCount}m"
        else -> null
    }

@Preview
@Composable
private fun ReachedDepthPreview() {
    JellyTubeTheme { ReachedDepth(data = ArcadeRunUiState.of(ArcadeGame.INTERVAL, hitCount = 12)) }
}
