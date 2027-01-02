package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.extension.lengthText

private val RISE = 34.dp

/** 이번에 자란 만큼. 느는 동안 옆의 글이 밀리지 않게 [finalMillimeters] 를 적을 자리를 미리 잡는다. */
@Composable
internal fun GrownPill(millimeters: Int, modifier: Modifier = Modifier, finalMillimeters: Int = millimeters) = Surface(
    modifier = modifier,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.tertiary,
    contentColor = MaterialTheme.colorScheme.onTertiary,
) {
    Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
        Text(modifier = Modifier.alpha(0f), text = grownText(finalMillimeters), style = MaterialTheme.typography.labelLarge, maxLines = 1)
        Text(text = grownText(millimeters), style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

private fun grownText(millimeters: Int): String = "+${lengthText(millimeters)}"

/** 생물에게서 떠올라 사라지는 자란 만큼. [progress] 는 그릴 때마다 읽고, 0 과 1 사이에서만 보인다. */
@Composable
internal fun RisingGrownPill(millimeters: Int, progress: () -> Float, modifier: Modifier = Modifier) = GrownPill(
    modifier = modifier
        .graphicsLayer {
            val risen = progress()
            val left = 1 - risen
            alpha = if (risen > 0 && risen < 1) 1 - risen * risen * risen else 0f
            translationY = -RISE.toPx() * (1 - left * left * left)
        }
        // 다른 글이 이미 알린 것이라, 다음에 들을 소리와 겹쳐 읽지 않는다.
        .clearAndSetSemantics {},
    millimeters = millimeters,
)

@Preview
@Composable
private fun GrownPillPreview() {
    JellyTubeTheme { GrownPill(millimeters = 12) }
}

@Preview
@Composable
private fun RisingGrownPillPreview() {
    JellyTubeTheme { RisingGrownPill(millimeters = 12, progress = { .2f }) }
}
