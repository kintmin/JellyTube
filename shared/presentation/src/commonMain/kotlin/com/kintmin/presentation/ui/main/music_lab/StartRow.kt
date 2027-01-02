package com.kintmin.presentation.ui.main.music_lab

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.presentation.animation.MovingCanvas
import com.kintmin.presentation.component.core.card.CardRowHorizontalPadding
import com.kintmin.presentation.component.core.card.CardRowIconGap
import com.kintmin.presentation.component.core.card.CardRowIconWidth
import com.kintmin.presentation.component.sea_creature.drawing.SeaPen
import com.kintmin.presentation.component.sea_creature.drawing.lightAndDrifts
import com.kintmin.presentation.ui.ear_training.common.waterAccentContent
import com.kintmin.presentation.ui.ear_training.common.waterAccentFill
import com.kintmin.presentation.ui.ear_training.common.waterColorsAt

private val PLAY_ROW_MIN_HEIGHT = 84.dp
private val STUDY_ROW_MIN_HEIGHT = 68.dp

/** 놀이 묶음의 첫 줄. 공부와 한눈에 갈리게 물속에 둔다. */
@Composable
internal fun PlayStartRow(title: String, description: String, onClick: () -> Unit) {
    Box {
        WaterBackdrop(modifier = Modifier.matchParentSize())
        CompositionLocalProvider(LocalContentColor provides JellyTubeTheme.colors.overlayContent) {
            StartRow(
                icon = Icons.Rounded.SportsEsports,
                title = title,
                description = description,
                minHeight = PLAY_ROW_MIN_HEIGHT,
                onClick = onClick,
                startMark = { StartMark(isOnWater = true) },
            )
        }
    }
}

/** 공부 묶음의 첫 줄. 지금 시작할 것이 없으면 [onClick] 이 null 이고, 글만 남는다. */
@Composable
internal fun StudyStartRow(title: String, description: String, onClick: (() -> Unit)?) = StartRow(
    icon = Icons.Rounded.School,
    title = title,
    description = description,
    minHeight = STUDY_ROW_MIN_HEIGHT,
    onClick = onClick,
    startMark = { if (onClick != null) StartMark(isOnWater = false) },
)

/** 줄 전체가 시작하는 버튼 하나다. 버튼만 누를 수 있으면 그 밖을 눌렀을 때 무엇이 될지 알 수 없다. */
@Composable
private fun StartRow(
    icon: ImageVector,
    title: String,
    description: String,
    minHeight: Dp,
    onClick: (() -> Unit)?,
    startMark: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = minHeight)
            .padding(horizontal = CardRowHorizontalPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CardRowIconGap),
    ) {
        Icon(
            modifier = Modifier.width(CardRowIconWidth).wrapContentWidth().size(24.dp),
            imageVector = icon,
            contentDescription = null,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = description, style = MaterialTheme.typography.bodyMedium)
        }
        startMark()
    }
}

@Composable
private fun StartMark(isOnWater: Boolean) {
    Surface(
        shape = ButtonDefaults.shape,
        color = if (isOnWater) waterAccentFill else MaterialTheme.colorScheme.primary,
        contentColor = if (isOnWater) waterAccentContent else MaterialTheme.colorScheme.onPrimary,
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            text = "시작",
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}

/** 아케이드의 물 한 조각. 첫 화면에는 움직이는 바다가 따로 있어 이것은 멈춰 둔다. */
@Composable
private fun WaterBackdrop(modifier: Modifier = Modifier) {
    val path = remember { Path() }
    MovingCanvas(modifier = modifier, isMoving = false) {
        drawRect(Brush.verticalGradient(waterColorsAt(depth = 0f)))
        SeaPen(this, path).lightAndDrifts(Sea.COAST, 0f)
    }
}

@Preview
@Composable
private fun PlayStartRowPreview() {
    JellyTubeTheme { PlayStartRow(title = "아케이드", description = "섞어서 한 판, 최고 18m", onClick = {}) }
}

@Preview
@Composable
private fun StudyStartRowPreview() {
    JellyTubeTheme { StudyStartRow(title = "트레이닝", description = "오늘의 연습 3개", onClick = {}) }
}

@Preview
@Composable
private fun StartMarkPreview() {
    JellyTubeTheme { StartMark(isOnWater = true) }
}

@Preview
@Composable
private fun WaterBackdropPreview() {
    JellyTubeTheme { WaterBackdrop(modifier = Modifier.fillMaxWidth().heightIn(min = PLAY_ROW_MIN_HEIGHT)) }
}
