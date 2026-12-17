package com.kintmin.presentation.ui.year_in_listening

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.component.artwork.AudioArtwork
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin

@Composable
internal fun YearTopItemView(rank: Int, item: YearTopItemUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = screenHorizontalMargin, vertical = 6.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            modifier = Modifier.width(20.dp),
            text = "$rank",
            style = MaterialTheme.typography.titleMedium,
            color = JellyTubeTheme.colors.contentMuted,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        AudioArtwork(
            modifier = Modifier.size(44.dp).clip(MaterialTheme.shapes.small),
            imageFileFullPath = item.imageFileFullPath,
        )
        Text(
            modifier = Modifier.weight(1f),
            text = item.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = item.valueText,
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.contentMuted,
        )
    }
}

@Preview
@Composable
private fun YearTopItemViewPreview() {
    JellyTubeTheme {
        YearTopItemView(rank = 1, item = YearInListeningUiState.getMock().topAudioMedias.first())
    }
}
