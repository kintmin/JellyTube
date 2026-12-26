package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.animation.SoundRipples

private val MAX_BUBBLE_SIZE = 72.dp

/** 이보다 작으면 무엇인지 알아볼 수 없어 그리지 않는다. */
private val MIN_BUBBLE_SIZE = 24.dp

/** 물결이 퍼지는 자리에 견준 가운데 방울의 크기. */
private const val BUBBLE_RATIO = 0.4f

/** 소리가 나는 동안 가운데에서 물결이 퍼진다. */
@Composable
internal fun ArcadeSceneView(isSounding: Boolean, modifier: Modifier = Modifier) {
    val colors = JellyTubeTheme.colors
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val bubbleSize = (minOf(maxWidth, maxHeight) * BUBBLE_RATIO).coerceAtMost(MAX_BUBBLE_SIZE)
        if (bubbleSize < MIN_BUBBLE_SIZE) return@BoxWithConstraints
        SoundRipples(
            modifier = Modifier.fillMaxSize(),
            isSounding = isSounding,
            innerRadius = bubbleSize / 2,
            color = colors.overlayContent,
        )
        Surface(shape = CircleShape, color = colors.overlayContentFaint, contentColor = colors.overlayContent) {
            Icon(
                modifier = Modifier.size(bubbleSize).padding(bubbleSize / 4),
                imageVector = if (isSounding) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.Hearing,
                contentDescription = null,
            )
        }
    }
}

@Preview
@Composable
private fun ArcadeSceneViewPreview() {
    JellyTubeTheme { ArcadeSceneView(modifier = Modifier.size(200.dp), isSounding = true) }
}
