package com.kintmin.presentation.ui.fullscreen.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.ui.fullscreen.FullscreenPin
import com.kintmin.presentation.ui.fullscreen.chrome.FloatingChrome

/**
 * 배치 편집 중의 위쪽 버튼과 아래 안내. 바꾼 것은 손을 뗄 때 이미 저장되므로 저장 버튼이 아니라
 * 편집을 끝내는 "완료" 하나를 둔다.
 */
@Composable
fun FullscreenEditChromeView(
    pinsLyrics: Boolean,
    pinsPlaybackBar: Boolean,
    pinsDisc: Boolean,
    onTogglePin: (FullscreenPin) -> Unit,
    onClickDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.align(Alignment.TopCenter).padding(8.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
        ) {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "항상 보이기", color = contentMuted, style = MaterialTheme.typography.labelMedium)
                PinChip(label = "가사", selected = pinsLyrics) { onTogglePin(FullscreenPin.LYRICS) }
                PinChip(label = "재생바", selected = pinsPlaybackBar) { onTogglePin(FullscreenPin.PLAYBACK_BAR) }
                PinChip(label = "음반", selected = pinsDisc) { onTogglePin(FullscreenPin.DISC) }
            }
        }
        FloatingChrome(modifier = Modifier.align(Alignment.TopEnd)) {
            TextButton(onClick = onClickDone) { Text(text = "완료", fontWeight = FontWeight.Bold) }
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                text = "빈 곳을 끌면 표지가 움직이고, 두 손가락으로 벌리면 확대됩니다",
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun PinChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label) },
        leadingIcon = if (selected) {
            { Icon(imageVector = Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
        } else {
            null
        },
    )
}

@Preview
@Composable
private fun FullscreenEditChromeViewPreview() {
    JellyTubeTheme {
        FullscreenEditChromeView(
            pinsLyrics = true,
            pinsPlaybackBar = false,
            pinsDisc = true,
            onTogglePin = {},
            onClickDone = {},
        )
    }
}
