package com.kintmin.presentation.ui.chord_studio.sample

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.musictheory.ChordStack
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.ui.chord_studio.text.description
import com.kintmin.presentation.ui.chord_studio.text.title

@Composable
internal fun SamplesHeader(title: String, showDivider: Boolean, description: String? = null) {
    Column {
        SectionHeader(text = title, showDivider = showDivider)
        if (description != null) {
            Text(
                modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(bottom = 4.dp),
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = JellyTubeTheme.colors.contentMuted,
            )
        }
    }
}

@Preview
@Composable
private fun SamplesHeaderPreview() {
    JellyTubeTheme {
        SamplesHeader(
            title = ChordStack.SECONDS.title,
            description = ChordStack.SECONDS.description,
            showDivider = true,
        )
    }
}
