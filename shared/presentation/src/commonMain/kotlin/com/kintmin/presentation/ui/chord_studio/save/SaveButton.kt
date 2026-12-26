package com.kintmin.presentation.ui.chord_studio.save

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

/** 어느 단계에서든 창의 오른쪽 위에 둔다. 그만두고 싶을 때 찾아 헤매면 만든 것을 버리고 나간다. */
@Composable
internal fun SaveButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        modifier = modifier.padding(start = 4.dp, end = 12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        onClick = onClick,
    ) {
        Text(text = "저장", maxLines = 1)
    }
}

@Preview
@Composable
private fun SaveButtonPreview() {
    JellyTubeTheme { SaveButton(onClick = {}) }
}
