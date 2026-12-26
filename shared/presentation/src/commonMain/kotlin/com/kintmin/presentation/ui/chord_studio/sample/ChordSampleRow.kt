package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.animation.NowPlayingBars

/**
 * [mark] 는 지금 만들던 것에서만 맞는 말이고, [picture] 는 글로 다 말하지 못하는 모양이다. 듣기만 하는 것이면 [actionText] 가 없다.
 * [footer] 는 줄의 너비를 다 쓰며 아래에 붙는다.
 */
@Composable
internal fun ChordSampleRow(
    name: String,
    term: String,
    detail: String,
    isSounding: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onClickAction: () -> Unit = {},
    mark: String? = null,
    picture: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = if (isSounding) "멈추기" else "듣기", onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(start = screenHorizontalMargin, end = if (actionText == null) screenHorizontalMargin else 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isSounding) {
                NowPlayingBars(
                    modifier = Modifier.size(24.dp).semantics { contentDescription = "재생 중" },
                    isPlaying = true,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = JellyTubeTheme.colors.contentSubtle,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                SampleTexts(name = name, term = term, detail = detail, mark = mark)
                picture?.invoke()
            }
            if (actionText != null) {
                TextButton(onClick = onClickAction, colors = JellyTubeButtonColors.text()) {
                    Text(actionText)
                }
            }
        }
        footer?.invoke()
    }
}

@Composable
internal fun SampleTexts(name: String, term: String, detail: String, mark: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = name, style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = term, style = MaterialTheme.typography.bodySmall)
            if (mark != null) {
                Text(text = mark, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = JellyTubeTheme.colors.contentMuted,
            )
        }
    }
}

@Preview
@Composable
private fun SampleTextsPreview() {
    JellyTubeTheme { SampleTexts(name = "포근하게 그리운", term = "장7화음, Cmaj7", detail = "재즈, 팝, 발라드", mark = "멜로디에 어울림") }
}

@Preview
@Composable
private fun ChordSampleRowPreview() {
    JellyTubeTheme {
        Column {
            ChordSampleRow(
                name = "포근하게 그리운",
                term = "장7화음, Cmaj7",
                detail = "인상주의, 재즈, 팝, 발라드, 소울",
                isSounding = false,
                onClick = {},
                actionText = "화음 보기",
                onClickAction = {},
            )
            ChordSampleRow(
                name = "두 세계가 부딪치는",
                term = "페트루시카 화음",
                detail = "스트라빈스키의 페트루시카(1911)에서 이름을 얻었습니다.",
                isSounding = true,
                onClick = {},
                actionText = "화음 보기",
                onClickAction = {},
                mark = "멜로디에 어울림",
            )
            ChordSampleRow(
                name = "후렴",
                term = "B",
                detail = "8마디. 더 높이 부르고 반주를 채웁니다.",
                isSounding = false,
                onClick = {},
            )
        }
    }
}
