package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.AchievementStatus
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.presentation.component.sea_creature.SeaCreatureTank
import com.kintmin.presentation.extension.lengthText
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.ui.ear_training.common.AchievementMedal
import com.kintmin.presentation.ui.ear_training.common.grouped
import com.kintmin.presentation.ui.ear_training.common.levelText
import com.kintmin.presentation.ui.ear_training.common.text

private val IMAGE_SIZE = IntSize(1080, 1350)
private const val IMAGE_RATIO = 1080f / 1350

/** 그림의 글자와 간격을 정한 너비(dp). 놓인 자리가 넓든 좁든 이 너비로 그린 것처럼 보인다. */
private const val DESIGN_WIDTH = 360f

private const val MAX_BADGES = 3

/** 공유할 그림. 화면에 보이는 크기와 상관없이 [layer] 에는 늘 같은 크기로 담긴다. */
@Composable
internal fun SeaCreatureShareImage(
    growth: SeaCreatureGrowth,
    achievements: AchievementStatus,
    layer: GraphicsLayer,
    modifier: Modifier = Modifier,
) {
    val badges = achievements.bestBadges.take(MAX_BADGES)
    BoxWithConstraints(
        modifier = modifier.aspectRatio(IMAGE_RATIO).drawWithContent {
            val enlarged = IMAGE_SIZE.width / size.width
            layer.record(size = IMAGE_SIZE) { scale(enlarged, pivot = Offset.Zero) { this@drawWithContent.drawContent() } }
            scale(1 / enlarged, pivot = Offset.Zero) { drawLayer(layer) }
        },
    ) {
        CompositionLocalProvider(LocalDensity provides Density(constraints.maxWidth / DESIGN_WIDTH, fontScale = 1f)) {
            Box(modifier = Modifier.fillMaxSize()) {
                SeaCreatureTank(
                    modifier = Modifier.fillMaxSize(),
                    growth = growth,
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        top = 20.dp,
                        end = 20.dp,
                        bottom = if (badges.isEmpty()) 100.dp else 216.dp,
                    ),
                )
                ShareImageText(
                    modifier = Modifier.align(Alignment.BottomStart),
                    growth = growth,
                    achievements = achievements,
                    badges = badges,
                )
            }
        }
    }
}

@Composable
private fun ShareImageText(
    growth: SeaCreatureGrowth,
    achievements: AchievementStatus,
    badges: List<Badge>,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    Column(modifier = modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${growth.creature.text.name} ${lengthText(growth.lengthMillimeters)}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colors.overlayContent,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(maxFontSize = MaterialTheme.typography.headlineSmall.fontSize),
            )
            if (achievements.correctCount > 0) {
                Text(
                    text = "소리를 듣고 ${grouped(achievements.correctCount)}번 맞혀 키웠습니다",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.overlayContentSecondary,
                )
            }
        }
        if (badges.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                badges.forEach { ShareImageBadge(badge = it, achievements = achievements) }
            }
        }
        Text(text = EditionFeatures.APP_NAME, style = MaterialTheme.typography.labelLarge, color = colors.overlayContentMuted)
    }
}

@Composable
private fun ShareImageBadge(badge: Badge, achievements: AchievementStatus, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AchievementMedal(
            modifier = Modifier.padding(bottom = 8.dp).size(56.dp),
            achievement = badge.achievement,
            earnedLevels = achievements.earnedLevelsOf(badge.achievement),
        )
        Text(
            text = badge.achievement.text.name,
            style = MaterialTheme.typography.labelMedium,
            color = JellyTubeTheme.colors.overlayContent,
        )
        Text(
            text = badge.achievement.levelText(badge.level),
            style = MaterialTheme.typography.labelMedium,
            color = JellyTubeTheme.colors.overlayContentSecondary,
        )
    }
}

@Preview
@Composable
private fun SeaCreatureShareImagePreview() {
    JellyTubeTheme {
        SeaCreatureShareImage(
            modifier = Modifier.fillMaxWidth(),
            growth = SeaCreatureGrowth(lengthMillimeters = 420),
            achievements = previewAchievements,
            layer = rememberGraphicsLayer(),
        )
    }
}

@Preview
@Composable
private fun ShareImageTextPreview() {
    JellyTubeTheme {
        ShareImageText(
            growth = SeaCreatureGrowth(lengthMillimeters = 420),
            achievements = previewAchievements,
            badges = previewAchievements.bestBadges.take(MAX_BADGES),
        )
    }
}

@Preview
@Composable
private fun ShareImageBadgePreview() {
    JellyTubeTheme { ShareImageBadge(badge = previewAchievements.earnedBadges.first().badge, achievements = previewAchievements) }
}
