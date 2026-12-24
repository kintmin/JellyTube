package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality

@Composable
internal fun ListenButtonsView(
    parts: List<EarTestPart>,
    leadInTonality: Tonality?,
    soundingPart: EarTestPart?,
    onClickPart: (EarTestPart) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        parts.forEach { part ->
            ListenButton(
                text = when (part) {
                    EarTestPart.WHOLE -> leadInTonality?.let { "${it.tonicName}부터 듣기" } ?: "다시 듣기"
                    EarTestPart.QUESTION -> "문제만 듣기"
                    EarTestPart.SOLUTION -> "풀이 듣기"
                },
                isSounding = soundingPart == part,
                onClick = { onClickPart(part) },
            )
        }
    }
}

@Composable
private fun ListenButton(text: String, isSounding: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics { if (isSounding) stateDescription = "재생 중, 누르면 멈춤" },
        colors = JellyTubeButtonColors.secondary(),
        // 기본 여백이면 폭 320dp 에서 두 버튼이 한 줄에 서지 못한다.
        contentPadding = PaddingValues(horizontal = 16.dp),
        onClick = onClick,
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            imageVector = if (isSounding) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            contentDescription = null,
        )
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}

@Preview
@Composable
private fun ListenButtonsViewPreview() {
    JellyTubeTheme {
        ListenButtonsView(
            parts = listOf(EarTestPart.WHOLE, EarTestPart.QUESTION),
            leadInTonality = Tonality.MAJOR,
            soundingPart = EarTestPart.WHOLE,
            onClickPart = {},
        )
    }
}
