package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionBarDefaults
import com.kintmin.presentation.component.core.BottomActionButton

/** 물 위에 놓는 [ResultActionBar]. */
@Composable
internal fun WaterActionBar(secondaryText: String, onClickSecondary: () -> Unit, primaryText: String, onClickPrimary: () -> Unit) {
    BottomActionBar {
        OutlinedButton(
            modifier = Modifier.padding(end = 8.dp).height(BottomActionBarDefaults.buttonHeight),
            shape = BottomActionBarDefaults.buttonShape,
            colors = JellyTubeButtonColors.secondary(),
            border = BorderStroke(1.dp, JellyTubeTheme.colors.overlayContentMuted),
            onClick = onClickSecondary,
        ) {
            Text(text = secondaryText, maxLines = 1)
        }
        BottomActionButton(modifier = Modifier.weight(1f), text = primaryText, onClick = onClickPrimary)
    }
}

@Preview
@Composable
private fun WaterActionBarPreview() {
    JellyTubeTheme { WaterActionBar(secondaryText = "나가기", onClickSecondary = {}, primaryText = "한 판 더", onClickPrimary = {}) }
}
