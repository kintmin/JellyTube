package com.kintmin.presentation.component.core.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

private val GAP = 12.dp

/** 한 줄의 카드가 모두 같은 크기인 격자. 글자가 커지면 [minCardWidth] 도 그만큼 넓혀 열을 줄인다. */
@Composable
fun <T> CardGrid(items: List<T>, minCardWidth: Dp, modifier: Modifier = Modifier, card: @Composable (item: T, modifier: Modifier) -> Unit) {
    BoxWithConstraints(modifier = modifier) {
        val minWidth = minCardWidth * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val columns = ((maxWidth + GAP) / (minWidth + GAP)).toInt().coerceIn(1, items.size)
        Column(verticalArrangement = Arrangement.spacedBy(GAP)) {
            items.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(GAP),
                ) {
                    row.forEach { card(it, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Preview
@Composable
private fun CardGridPreview() {
    JellyTubeTheme {
        CardGrid(items = listOf("요각류", "딱총새우", "어린 문어", "닭새우"), minCardWidth = 96.dp) { name, modifier ->
            Card(modifier = modifier) { Text(modifier = Modifier.padding(12.dp), text = name) }
        }
    }
}
