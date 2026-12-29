package com.kintmin.presentation.component.core.card

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

/**
 * 화면에서 가장 먼저 눌러 볼 곳으로 들어가는 큰 카드. 맨 위에 하나만 둔다.
 *
 * 화면이 아니라 바텀시트를 열면 [opensScreen] 을 꺼 화살표를 뗀다. [footer] 에는 같은 일을 하는 작은 [CardRow] 를 잇는다.
 */
@Composable
fun NavigateCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    note: String? = null,
    opensScreen: Boolean = true,
    footer: (@Composable () -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = CardRowHorizontalPadding, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(CardRowIconWidth),
            )
            Spacer(Modifier.width(CardRowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (note != null) {
                    Text(
                        modifier = Modifier.padding(top = 4.dp),
                        text = note,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            if (opensScreen) Icon(imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
        footer?.invoke()
    }
}

@Preview
@Composable
private fun NavigateCardPreview() {
    JellyTubeTheme {
        NavigateCard(
            icon = Icons.Rounded.FolderOpen,
            title = "파일에서 가져오기",
            description = "파일이나 폴더째 복사해서 들입니다",
            onClick = {},
        )
    }
}
