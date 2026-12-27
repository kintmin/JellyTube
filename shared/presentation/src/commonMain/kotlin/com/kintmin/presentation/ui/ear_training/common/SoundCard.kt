package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

/** 누르면 [text] 의 소리가 나는 카드. 울리는 동안 다시 누르면 멈춘다. */
@Composable
internal fun SoundCard(text: ChoiceText, isSounding: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedCard(
        modifier = modifier.semantics {
            contentDescription = listOf(text.spoken, text.detail, "듣기").filter { it.isNotEmpty() }.joinToString()
            if (isSounding) stateDescription = "재생 중, 누르면 멈춤"
        },
        shape = MaterialTheme.shapes.small,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                modifier = Modifier.size(20.dp),
                imageVector = if (isSounding) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = if (isSounding) MaterialTheme.colorScheme.tertiary else JellyTubeTheme.colors.contentSubtle,
            )
            Column {
                Text(text = text.name, style = MaterialTheme.typography.titleMedium)
                if (text.detail.isNotEmpty()) {
                    Text(text = text.detail, style = MaterialTheme.typography.labelMedium, color = JellyTubeTheme.colors.contentSubtle)
                }
            }
        }
    }
}

@Preview
@Composable
private fun SoundCardPreview() {
    JellyTubeTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SoundCard(text = ChoiceText(name = "완전5도", detail = "반음 7개"), isSounding = true, onClick = {})
            SoundCard(text = ChoiceText(name = "솔", detail = ""), isSounding = false, onClick = {})
        }
    }
}
