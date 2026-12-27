package com.kintmin.presentation.ui.ear_training.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionBarDefaults
import com.kintmin.presentation.component.core.BottomActionButton

/** 다 풀고 난 뒤에 할 것 두 가지. */
@Composable
internal fun ResultActionBar(secondaryText: String, onClickSecondary: () -> Unit, primaryText: String, onClickPrimary: () -> Unit) {
    BottomActionBar {
        OutlinedButton(
            modifier = Modifier.padding(end = 8.dp).height(BottomActionBarDefaults.buttonHeight),
            shape = BottomActionBarDefaults.buttonShape,
            // 내용이 이 아래까지 스크롤되므로 비치면 글자가 겹쳐 읽을 수 없다.
            colors = JellyTubeButtonColors.secondary().copy(containerColor = MaterialTheme.colorScheme.background),
            onClick = onClickSecondary,
        ) {
            Text(text = secondaryText, maxLines = 1)
        }
        BottomActionButton(modifier = Modifier.weight(1f), text = primaryText, onClick = onClickPrimary)
    }
}

@Preview
@Composable
private fun ResultActionBarPreview() {
    JellyTubeTheme {
        ResultActionBar(secondaryText = "한 번 더", onClickSecondary = {}, primaryText = "마치기", onClickPrimary = {})
    }
}
