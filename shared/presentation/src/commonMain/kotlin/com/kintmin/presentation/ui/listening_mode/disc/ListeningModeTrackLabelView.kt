package com.kintmin.presentation.ui.listening_mode.disc

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.PillShape
import com.kintmin.presentation.ui.listening_mode.FAR_TRACK_LABEL_ALPHA
import com.kintmin.presentation.ui.listening_mode.ListeningModeTrackUiState
import com.kintmin.presentation.ui.listening_mode.NEAR_TRACK_LABEL_ALPHA
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlate
import com.kintmin.presentation.ui.listening_mode.glass.GlassPlateRegistry
import com.kintmin.presentation.ui.listening_mode.glass.rememberGlassPlateRegistry

/** 음반 원호 위의 곡 이름 하나. 가운데([distance] 0)만 굵고 아티스트를 함께 보이며, 멀수록 흐리다. */
@Composable
fun ListeningModeTrackLabelView(
    track: ListeningModeTrackUiState,
    distance: Int,
    glassRegistry: GlassPlateRegistry,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        GlassPlate(
            registry = glassRegistry,
            key = "disc-label-$distance-${track.mediaId}",
            shape = PillShape,
            modifier = Modifier
                .widthIn(max = 190.dp)
                .alpha(if (distance == 0) 1f else if (distance == 1) NEAR_TRACK_LABEL_ALPHA else FAR_TRACK_LABEL_ALPHA)
                .clip(CircleShape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = if (distance == 0) 8.dp else 6.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = track.title,
                    color = JellyTubeTheme.colors.overlayContent,
                    style = if (distance == 0) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                    fontWeight = if (distance == 0) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                )
                if (distance == 0) {
                    Text(
                        text = track.artist,
                        color = JellyTubeTheme.colors.overlayContentSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun ListeningModeTrackLabelViewPreview() {
    JellyTubeTheme {
        ListeningModeTrackLabelView(
            track = ListeningModeTrackUiState(1, "비 오는 날의 노래", "아티스트", null),
            distance = 0,
            glassRegistry = rememberGlassPlateRegistry(),
            onClick = {},
        )
    }
}
