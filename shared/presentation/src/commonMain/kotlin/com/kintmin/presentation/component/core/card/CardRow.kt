package com.kintmin.presentation.component.core.card

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.list.ActionRowNavigateIcon

// NavigateCard 와 CardRow 의 글과 화살표가 한 선에 서게 하는 값이다.
internal val CardRowHorizontalPadding = 20.dp
internal val CardRowIconWidth = 32.dp
internal val CardRowIconGap = 16.dp

internal val CardRowVerticalPadding = 14.dp

/** [NavigateCard] 아래에서 성격이 같은 [CardRow] 를 묶는 카드. */
@Composable
fun CardRowGroup(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        content = content,
    )
}

/** 카드 안에서 다른 화면으로 들어가는 한 줄. [value] 는 지금 어떤지 알리는 짧은 글로, 제목의 맞은편에 적는다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    description: String? = null,
    value: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = CardRowHorizontalPadding, vertical = CardRowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CardRowIconGap),
    ) {
        Icon(
            modifier = Modifier.width(CardRowIconWidth).wrapContentWidth().size(24.dp),
            imageVector = icon,
            contentDescription = null,
        )
        Column(modifier = Modifier.weight(1f)) {
            // 글자를 키워 한 줄에 들어가지 않으면 값이 아래로 내려간다.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                if (value != null) {
                    Text(text = value, style = MaterialTheme.typography.bodyMedium, color = JellyTubeTheme.colors.contentMuted)
                }
            }
            if (description != null) {
                Text(text = description, style = MaterialTheme.typography.bodyMedium, color = JellyTubeTheme.colors.contentMuted)
            }
        }
        ActionRowNavigateIcon(contentDescription = null)
    }
}

@Composable
fun CardRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = CardRowHorizontalPadding),
        color = LocalContentColor.current.copy(alpha = CARD_ROW_DIVIDER_ALPHA),
    )
}

@Preview
@Composable
private fun CardRowGroupPreview() {
    JellyTubeTheme {
        CardRowGroup {
            CardRow(
                icon = Icons.Rounded.Interests,
                title = "화음 만들기",
                description = "화음부터 붙이면서 곡을 만듭니다",
                onClick = {},
            )
            CardRowDivider()
            CardRow(icon = Icons.Rounded.Piano, title = "프로젝트 만들기", value = "3개", onClick = {})
        }
    }
}
