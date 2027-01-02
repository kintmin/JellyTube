package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.animation.MovingCanvas
import com.kintmin.presentation.component.sea_creature.drawing.RisingBubbles
import com.kintmin.presentation.component.sea_creature.drawing.SeaPen
import com.kintmin.presentation.component.sea_creature.drawing.creature
import com.kintmin.presentation.component.sea_creature.drawing.lightAndDrifts
import com.kintmin.presentation.component.sea_creature.drawing.water

/** 갓 만난 생물의 크기. 다음 생물에 가까워질수록 자리를 가득 채운다. */
private const val NEWCOMER_SCALE = .78f

/** 자란 만큼의 크기. 자리에 대한 비율이다. */
internal val SeaCreatureGrowth.tankScale: Float get() = lerp(NEWCOMER_SCALE, 1f, progress)

private const val BUBBLES_ON_TOUCH = 5
private const val NEXT_BUBBLE_MILLIS = 130L

/** 지금 함께하는 생물. 자란 만큼 커 보인다. */
@Composable
fun SeaCreatureTank(
    growth: SeaCreatureGrowth,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    hasWater: Boolean = true,
    isTouchable: Boolean = false,
) = SeaCreatureTank(
    creature = growth.creature,
    modifier = modifier,
    contentPadding = contentPadding,
    scale = growth.tankScale,
    hasWater = hasWater,
    isTouchable = isTouchable,
)

/**
 * 사는 바다에 있는 생물. [contentPadding] 에는 물만 두고, [scale] 이 1 이면 생물이 남은 자리를 가득 채운다.
 * [hasWater] 가 아니면 뒤에 깔아 둔 물이 비친다. [isTouchable] 이면 누른 자리에서 공기방울이 오른다.
 */
@Composable
fun SeaCreatureTank(
    creature: SeaCreature,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    scale: Float = 1f,
    hasWater: Boolean = true,
    isTouchable: Boolean = false,
) {
    val path = remember { Path() }
    val bubbles = remember { RisingBubbles() }
    val touch = if (isTouchable) Modifier.pointerInput(bubbles) { blowWhilePressed(bubbles) } else Modifier
    MovingCanvas(modifier = modifier.clipToBounds().then(touch)) { seconds ->
        val pen = SeaPen(this, path)
        if (hasWater) pen.water(creature.sea)
        pen.lightAndDrifts(creature.sea, seconds)
        inset(
            left = contentPadding.calculateLeftPadding(layoutDirection).toPx(),
            top = contentPadding.calculateTopPadding().toPx(),
            right = contentPadding.calculateRightPadding(layoutDirection).toPx(),
            bottom = contentPadding.calculateBottomPadding().toPx(),
        ) {
            scale(scale) { pen.creature(creature, seconds) }
        }
        bubbles.draw(pen)
    }
}

/** 손길을 가로채지 않는다. 끌어서 화면이 움직이기 시작하면 방울이 멎는다. */
private suspend fun PointerInputScope.blowWhilePressed(bubbles: RisingBubbles) = awaitEachGesture {
    var finger = awaitFirstDown(requireUnconsumed = false)
    bubbles.blow(finger.position, count = BUBBLES_ON_TOUCH)
    while (finger.pressed && !finger.isConsumed) {
        val hasMoved = withTimeoutOrNull(NEXT_BUBBLE_MILLIS) {
            do finger = awaitPointerEvent(PointerEventPass.Final).changes.first() while (finger.pressed && !finger.isConsumed)
        }
        if (hasMoved == null) bubbles.blow(finger.position, count = 1)
    }
}

@Preview
@Composable
private fun SeaCreatureTankPreview() {
    JellyTubeTheme {
        SeaCreatureTank(
            growth = SeaCreatureGrowth(lengthMillimeters = 4_200),
            modifier = Modifier
                .width(360.dp)
                .aspectRatio(1.8f),
        )
    }
}
