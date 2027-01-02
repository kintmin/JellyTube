package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.rule.ArcadeRun

@Composable
internal fun ArcadeHudView(depth: Int, livesLeft: Int, onClickClose: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().heightIn(min = JellyTubeTopAppBarDefaults.height)) {
        IconButton(modifier = Modifier.align(Alignment.CenterStart), onClick = onClickClose) {
            Icon(
                modifier = Modifier.size(JellyTubeTopAppBarDefaults.iconSize),
                imageVector = Icons.Rounded.Close,
                contentDescription = "그만하기",
            )
        }
        DepthText(
            modifier = Modifier.align(Alignment.Center),
            depth = depth,
            style = MaterialTheme.typography.headlineMedium,
            unitStyle = MaterialTheme.typography.titleMedium,
        )
        AirBubbles(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = screenHorizontalMargin)
                .clearAndSetSemantics { contentDescription = "공기방울 ${livesLeft}개 남음" },
            livesLeft = livesLeft,
        )
    }
}

@Composable
internal fun AirBubbles(livesLeft: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(ArcadeRun.LIVES) { index -> AirBubble(isLeft = index < livesLeft) }
    }
}

@Composable
internal fun DepthText(depth: Int, style: TextStyle, unitStyle: TextStyle, modifier: Modifier = Modifier) {
    Row(modifier = modifier.clearAndSetSemantics { contentDescription = "깊이 ${depth}m" }) {
        Text(modifier = Modifier.alignByBaseline(), text = "$depth", style = style)
        Text(modifier = Modifier.alignByBaseline(), text = "m", style = unitStyle)
    }
}

/** 터진 방울은 자리만 남긴다. */
@Composable
private fun AirBubble(isLeft: Boolean) {
    val colors = JellyTubeTheme.colors
    Surface(
        shape = CircleShape,
        color = if (isLeft) colors.overlayContent else Color.Transparent,
        border = if (isLeft) null else BorderStroke(1.dp, colors.overlayContentMuted),
    ) {
        Spacer(Modifier.size(14.dp))
    }
}

@Preview
@Composable
private fun ArcadeHudViewPreview() {
    JellyTubeTheme { ArcadeHudView(depth = 12, livesLeft = 2, onClickClose = {}) }
}

@Preview
@Composable
private fun DepthTextPreview() {
    JellyTubeTheme {
        DepthText(depth = 12, style = MaterialTheme.typography.displayLarge, unitStyle = MaterialTheme.typography.headlineMedium)
    }
}

@Preview
@Composable
private fun AirBubblesPreview() {
    JellyTubeTheme { AirBubbles(livesLeft = 2) }
}

@Preview
@Composable
private fun AirBubblePreview() {
    JellyTubeTheme { AirBubble(isLeft = true) }
}
