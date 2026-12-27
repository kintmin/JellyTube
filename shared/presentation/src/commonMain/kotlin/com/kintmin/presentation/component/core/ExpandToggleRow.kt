package com.kintmin.presentation.component.core

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin

/** 접어 둔 것을 펼치고 다시 접는 줄. */
@Composable
fun ExpandToggleRow(isExpanded: Boolean, expandText: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = screenHorizontalMargin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = if (isExpanded) "접기" else expandText,
            style = MaterialTheme.typography.bodyMedium,
            color = JellyTubeTheme.colors.accentContent,
        )
        Icon(
            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = JellyTubeTheme.colors.accentContent,
        )
    }
}

@Preview
@Composable
private fun ExpandToggleRowPreview() {
    JellyTubeTheme {
        Column {
            ExpandToggleRow(isExpanded = false, expandText = "더 보기", onClick = {})
            ExpandToggleRow(isExpanded = true, expandText = "더 보기", onClick = {})
        }
    }
}
