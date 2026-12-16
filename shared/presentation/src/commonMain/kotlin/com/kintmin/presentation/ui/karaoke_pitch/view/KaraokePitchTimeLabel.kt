package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.ui.karaoke_pitch.TIME_LABEL_BACKGROUND_ALPHA
import kotlin.time.Duration.Companion.milliseconds

/**
 * 롤 위에 띄우는 재생 시간. 롤 맨 위는 보이는 음표 위로 남겨 둔 여백 행이라 음표를 잘 가리지 않는다.
 * 누를 것이 아니라 테두리 없이 반투명 배경만 깔고, 터치는 아래 롤로 넘긴다.
 */
@Composable
fun KaraokePitchTimeLabel(
    modifier: Modifier,
    positionMs: Long,
    durationMs: Long,
) {
    Text(
        modifier = modifier
            .padding(8.dp)
            .background(
                color = MaterialTheme.colorScheme.surface.copy(alpha = TIME_LABEL_BACKGROUND_ALPHA),
                shape = MaterialTheme.shapes.small,
            )
            .padding(horizontal = 8.dp, vertical = 2.dp),
        text = "${positionMs.milliseconds.to_hh_colon_mm_colon_ss()} / ${durationMs.milliseconds.to_hh_colon_mm_colon_ss()}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Preview
@Composable
private fun KaraokePitchTimeLabelPreview() {
    JellyTubeTheme {
        KaraokePitchTimeLabel(
            modifier = Modifier,
            positionMs = 83_000,
            durationMs = 240_000,
        )
    }
}
