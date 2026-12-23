package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.animation.NowPlayingBars
import com.kintmin.presentation.ui.chord_studio.text.ChordText
import com.kintmin.presentation.ui.chord_studio.text.text

@Composable
internal fun ChordSampleRow(
    text: ChordText,
    isSounding: Boolean,
    onClick: () -> Unit,
    onClickShowChord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(onClickLabel = if (isSounding) "멈추기" else "듣기", onClick = onClick)
            .padding(start = screenHorizontalMargin, end = 4.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isSounding) {
            NowPlayingBars(
                modifier = Modifier.size(24.dp).semantics { contentDescription = "재생 중" },
                isPlaying = true,
                color = MaterialTheme.colorScheme.tertiary,
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = JellyTubeTheme.colors.contentSubtle,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = text.name, style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = text.term, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = text.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = JellyTubeTheme.colors.contentMuted,
                )
            }
        }
        TextButton(onClick = onClickShowChord, colors = JellyTubeButtonColors.text()) {
            Text("화음 보기")
        }
    }
}

@Preview
@Composable
private fun ChordSampleRowPreview() {
    JellyTubeTheme {
        Column {
            ChordSampleRow(text = ChordKind.MAJOR_7.text, isSounding = false, onClick = {}, onClickShowChord = {})
            ChordSampleRow(text = ChordKind.PETRUSHKA.text, isSounding = true, onClick = {}, onClickShowChord = {})
            ChordSampleRow(
                text = ChordConnection.CHROMATIC_MEDIANT.text,
                isSounding = false,
                onClick = {},
                onClickShowChord = {},
            )
        }
    }
}
