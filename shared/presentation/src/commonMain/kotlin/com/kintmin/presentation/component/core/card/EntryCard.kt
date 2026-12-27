package com.kintmin.presentation.component.core.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.list.ActionRowNavigateIcon

/** 맨 위의 [NavigateCard] 아래에 늘어놓는 들어가는 카드. */
@Composable
fun EntryCard(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    OutlinedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            if (description == null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                )
            } else {
                Column(modifier = Modifier.weight(1f).padding(vertical = 12.dp)) {
                    Text(text = title, style = MaterialTheme.typography.labelLarge)
                    Text(text = description, style = MaterialTheme.typography.bodyMedium, color = JellyTubeTheme.colors.contentMuted)
                }
            }
            trailing?.invoke()
        }
    }
}

@Preview
@Composable
private fun EntryCardPreview() {
    JellyTubeTheme {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EntryCard(icon = Icons.Rounded.Piano, title = "멜로디 만들기", onClick = {})
            EntryCard(
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.Hearing,
                title = "자유 연습",
                description = "원하는 것만 골라 풀어 봅니다",
                onClick = {},
                trailing = { ActionRowNavigateIcon(contentDescription = null) },
            )
        }
    }
}
