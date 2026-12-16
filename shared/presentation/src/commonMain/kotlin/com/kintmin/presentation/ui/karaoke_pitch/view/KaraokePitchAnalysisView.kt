package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchProgress
import com.kintmin.presentation.designsystem.component.DelayedProgressIndicator
import com.kintmin.presentation.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.presentation.designsystem.component.list.EmptyStateView
import com.kintmin.presentation.designsystem.theme.JellyTubeButtonColors
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.extension.toFileSizeText
import com.kintmin.presentation.ui.karaoke_pitch.KaraokePitchUiState.Failure
import com.kintmin.presentation.ui.karaoke_pitch.KaraokePitchUiState.Phase
import kotlin.math.roundToInt

/** 분석 결과가 없을 때의 화면. 분석은 사용자가 눌러야 시작한다 — 처음에는 큰 파일을 받기 때문이다. */
@Composable
fun KaraokePitchAnalysisView(
    modifier: Modifier,
    phase: Phase,
    onClickAnalyze: () -> Unit,
    onClickCancel: () -> Unit,
) {
    when (phase) {
        Phase.Loading, is Phase.Analyzed -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            DelayedProgressIndicator()
        }

        is Phase.NotAnalyzed -> EmptyStateView(
            modifier = modifier,
            icon = Icons.Rounded.GraphicEq,
            title = "노래 음정을 분석합니다",
            description = buildString {
                if (phase.downloadBytes > 0) append("처음 한 번 분석 도구 ${phase.downloadBytes.toFileSizeText()}를 받습니다.\n")
                append("곡 길이와 기기에 따라 수십 초에서 몇 분 걸리고, 그동안 이 화면에 머물러야 합니다.")
            },
            actionText = if (phase.downloadBytes > 0) "받고 분석하기" else "분석하기",
            onClickAction = onClickAnalyze,
        )

        is Phase.Analyzing -> AnalyzingView(modifier, phase.progress, onClickCancel)

        is Phase.Failed -> {
            val (title, description) = phase.failure.texts(phase.detail)
            EmptyStateView(
                modifier = modifier,
                icon = Icons.Rounded.ErrorOutline,
                title = title,
                description = description,
                actionText = "다시 시도".takeIf { phase.failure != Failure.UnsupportedDevice },
                onClickAction = onClickAnalyze,
            )
        }
    }
}

@Composable
private fun AnalyzingView(modifier: Modifier, progress: KaraokePitchProgress?, onClickCancel: () -> Unit) {
    val (label, fraction) = when (progress) {
        is KaraokePitchProgress.Downloading -> "분석 도구 받는 중" to progress.fraction
        is KaraokePitchProgress.Analyzing -> "음정 분석 중" to progress.done.toFloat() / progress.total.coerceAtLeast(1)
        KaraokePitchProgress.Decoding -> "음원 읽는 중" to null
        null, is KaraokePitchProgress.Done -> "준비 중" to null
    }
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(imageVector = Icons.Rounded.GraphicEq, contentDescription = null, tint = JellyTubeTheme.colors.contentMuted)
        Text(
            text = fraction?.let { "$label ${(it * 100).roundToInt()}%" } ?: label,
            style = MaterialTheme.typography.titleMedium,
        )
        if (fraction != null) {
            LinearProgressIndicator(color = JellyTubeProgressIndicatorDefaults.color, progress = { fraction }, modifier = Modifier.fillMaxWidth())
        } else {
            LinearProgressIndicator(color = JellyTubeProgressIndicatorDefaults.color, modifier = Modifier.fillMaxWidth())
        }
        Text(
            text = "몇 분 걸릴 수 있습니다. 화면을 떠나면 분석이 멈춥니다.",
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.contentMuted,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(onClick = onClickCancel, colors = JellyTubeButtonColors.secondary()) { Text("취소") }
    }
}

private fun Failure.texts(detail: String?): Pair<String, String> = when (this) {
    Failure.Download -> "분석 도구를 받지 못했습니다" to "인터넷 연결을 확인한 뒤 다시 시도해 주세요."
    Failure.Integrity -> "받은 분석 도구가 손상됐습니다" to "받는 중에 파일이 깨졌습니다. 다시 받아 봅니다."
    Failure.UnsupportedDevice -> "이 기기에서는 분석할 수 없습니다" to "이 기기의 CPU 에 맞는 분석 도구가 아직 없습니다."
    Failure.Decode -> "음원 파일을 읽지 못했습니다" to "파일이 손상됐거나 이 기기가 풀지 못하는 형식일 수 있습니다."
    Failure.NoVoice -> "노래 목소리를 찾지 못했습니다" to "연주곡이거나 목소리가 작게 녹음된 곡일 수 있습니다."
    Failure.Unknown -> "분석하지 못했습니다" to (detail ?: "다시 시도해 주세요.")
}

@Preview
@Composable
private fun KaraokePitchAnalysisViewNotAnalyzedPreview() {
    JellyTubeTheme {
        KaraokePitchAnalysisView(Modifier, Phase.NotAnalyzed(downloadBytes = 108_000_000), {}, {})
    }
}

@Preview
@Composable
private fun KaraokePitchAnalysisViewAnalyzingPreview() {
    JellyTubeTheme {
        KaraokePitchAnalysisView(Modifier, Phase.Analyzing(KaraokePitchProgress.Analyzing(done = 9, total = 24)), {}, {})
    }
}

@Preview
@Composable
private fun KaraokePitchAnalysisViewFailedPreview() {
    JellyTubeTheme {
        KaraokePitchAnalysisView(Modifier, Phase.Failed(Failure.NoVoice), {}, {})
    }
}
