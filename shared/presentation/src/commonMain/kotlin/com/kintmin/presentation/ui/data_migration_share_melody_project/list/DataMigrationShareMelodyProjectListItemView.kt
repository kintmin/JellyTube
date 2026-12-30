package com.kintmin.presentation.ui.data_migration_share_melody_project.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeCardDefaults
import com.kintmin.presentation.component.ScoreThumbnail
import com.kintmin.presentation.component.core.list.SelectionCheckIndicator
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin

@Composable
fun DataMigrationShareMelodyProjectListItemView(
    modifier: Modifier,
    data: DataMigrationShareMelodyProjectListItemUiState,
    onClick: () -> Unit,
) {
    Card(modifier, shape = RectangleShape, colors = JellyTubeCardDefaults.cardColors()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !data.isUnreadable, onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectionCheckIndicator(isChecked = data.isChecked)

            ScoreThumbnail(
                score = data.score,
                modifier = Modifier.size(width = 88.dp, height = 52.dp).clip(MaterialTheme.shapes.small),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = screenHorizontalMargin),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = data.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (data.isUnreadable) JellyTubeTheme.colors.contentDisabled else Color.Unspecified,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (data.isUnreadable) {
                    Text(text = "읽을 수 없어 보낼 수 없습니다", style = MaterialTheme.typography.bodySmall, color = JellyTubeTheme.colors.contentMuted)
                    return@Column
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text = data.playTime ?: "-:--", style = MaterialTheme.typography.bodySmall, color = JellyTubeTheme.colors.contentMuted)
                    Text(text = data.changedDate, style = MaterialTheme.typography.bodySmall, color = JellyTubeTheme.colors.contentMuted)
                }
            }
        }
    }
}

@Preview
@Composable
private fun DataMigrationShareMelodyProjectListItemViewPreview() {
    JellyTubeTheme {
        DataMigrationShareMelodyProjectListItemView(
            modifier = Modifier.height(64.dp),
            data = DataMigrationShareMelodyProjectListItemUiState.getMock(),
            onClick = {},
        )
    }
}
