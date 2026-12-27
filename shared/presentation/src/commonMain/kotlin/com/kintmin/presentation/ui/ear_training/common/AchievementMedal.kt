package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Expand
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.JoinInner
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.ScubaDiving
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Achievement

private const val RING_WIDTH = .07f
private const val DISC_SIZE = .76f
private const val ICON_SIZE = .44f
private const val GAP_ANGLE = 26f

/** 업적의 메달. 하나라도 받으면 가운데가 차고, 둘레는 단계마다 한 칸씩 [earnedLevels] 만큼 찬다. */
@Composable
internal fun AchievementMedal(achievement: Achievement, earnedLevels: Set<Int>, modifier: Modifier = Modifier) {
    val colors = JellyTubeTheme.colors
    val iconColor = if (earnedLevels.isEmpty()) colors.overlayContentMuted else MaterialTheme.colorScheme.onTertiary
    val discColor = if (earnedLevels.isEmpty()) colors.overlayScrimSoft else colors.accentLight
    val icon = rememberVectorPainter(achievement.icon)
    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        val ringWidth = diameter * RING_WIDTH
        val ringSize = Size(diameter - ringWidth, diameter - ringWidth)
        val topLeft = center - Offset(ringSize.width / 2, ringSize.height / 2)
        val slot = 360f / achievement.levels.size
        achievement.levels.forEachIndexed { index, level ->
            drawArc(
                color = if (level in earnedLevels) colors.accentLight else colors.overlayContentFaint,
                startAngle = -90 + index * slot + GAP_ANGLE / 2,
                sweepAngle = slot - GAP_ANGLE,
                useCenter = false,
                topLeft = topLeft,
                size = ringSize,
                style = Stroke(ringWidth, cap = StrokeCap.Round),
            )
        }
        drawCircle(color = discColor, radius = diameter * DISC_SIZE / 2)
        val iconSize = diameter * ICON_SIZE
        translate(center.x - iconSize / 2, center.y - iconSize / 2) {
            with(icon) { draw(Size(iconSize, iconSize), colorFilter = ColorFilter.tint(iconColor)) }
        }
    }
}

private val Achievement.icon: ImageVector
    get() = when (this) {
        Achievement.ARCADE_DEPTH -> Icons.Rounded.ScubaDiving
        Achievement.ARCADE_HIT_STREAK -> Icons.Rounded.BubbleChart
        Achievement.EVERY_GAME_DEPTH -> Icons.Rounded.Waves
        Achievement.PRACTICE_STREAK -> Icons.Rounded.EventAvailable
        Achievement.CORRECT_ANSWERS -> Icons.Rounded.Grain
        Achievement.SOLVED_PAIRS -> Icons.Rounded.JoinInner
        Achievement.INTERVAL_EAR -> Icons.Rounded.Expand
        Achievement.CHORD_EAR -> Icons.Rounded.Layers
        Achievement.DEGREE_EAR -> Icons.Rounded.Piano
        Achievement.HARMONY_EAR -> Icons.Rounded.Timeline
        Achievement.RHYTHM_EAR -> Icons.Rounded.GraphicEq
        Achievement.MELODY_EAR -> Icons.Rounded.MusicNote
    }

@Preview
@Composable
private fun AchievementMedalPreview() {
    JellyTubeTheme {
        Row(
            modifier = Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AchievementMedal(modifier = Modifier.size(64.dp), achievement = Achievement.ARCADE_DEPTH, earnedLevels = setOf(10, 20))
            AchievementMedal(modifier = Modifier.size(64.dp), achievement = Achievement.RHYTHM_EAR, earnedLevels = emptySet())
        }
    }
}
