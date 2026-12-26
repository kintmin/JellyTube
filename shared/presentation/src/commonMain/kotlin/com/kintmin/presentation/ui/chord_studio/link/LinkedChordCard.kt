package com.kintmin.presentation.ui.chord_studio.link

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

/** [symbol] 이 null 이면 아직 없는 화음의 자리다. [isSelected] 는 고르는 줄이 아니면 null 이다. */
@Composable
internal fun LinkedChordCard(
    symbol: String?,
    name: String,
    isSelected: Boolean?,
    isSounding: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JellyTubeTheme.colors
    val soundingColor = MaterialTheme.colorScheme.tertiary
    val symbolColor = if (isSounding) soundingColor else MaterialTheme.colorScheme.onSurface
    OutlinedCard(
        modifier = modifier.semantics {
            if (isSelected != null) {
                selected = isSelected
                onClick(label = if (symbol == null) "고르기" else "골라서 듣기", action = null)
            }
            if (isSounding) stateDescription = "재생 중"
        },
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        border = if (isSelected == true) BorderStroke(2.dp, colors.accentContent) else CardDefaults.outlinedCardBorder(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val height = 3.dp.toPx()
                    if (isSounding) drawRect(soundingColor, Offset(0f, size.height - height), Size(size.width, height))
                }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            if (symbol == null) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null, tint = symbolColor)
            } else {
                Text(
                    modifier = Modifier.width(IntrinsicSize.Max),
                    text = symbol,
                    style = MaterialTheme.typography.titleMedium,
                    color = symbolColor,
                    maxLines = 1,
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.bodySmall,
                color = colors.contentMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun LinkedChordCardPreview() {
    JellyTubeTheme {
        LinkedChordCard(symbol = "Cmaj7", name = "포근하게 그리운", isSelected = true, isSounding = true, onClick = {})
    }
}
