package com.kintmin.presentation.ui.melody_edit.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.JellyTubeSlider
import com.kintmin.presentation.component.core.dialog.DialogColumn
import com.kintmin.presentation.component.core.dialog.JellyTubeDialog
import kotlin.math.roundToInt

/** 레이어의 소리 크기. 들으면서 맞추도록 끄는 대로 바로 반영한다. */
@Composable
fun MelodyVolumeDialog(
    isShow: Boolean,
    volume: Float,
    onChange: (Float) -> Unit,
    onChangeFinished: () -> Unit,
    onDismiss: () -> Unit,
) {
    JellyTubeDialog(showDialog = isShow, onDismiss = onDismiss) {
        DialogColumn(title = "소리 크기") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                JellyTubeSlider(
                    modifier = Modifier.weight(1f),
                    value = volume,
                    onValueChange = onChange,
                    onValueChangeFinished = onChangeFinished,
                )
                Text(text = "${(volume * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
            }
            TextButton(modifier = Modifier.align(Alignment.End), colors = JellyTubeButtonColors.text(), onClick = onDismiss) {
                Text("닫기")
            }
        }
    }
}

@Preview
@Composable
private fun MelodyVolumeDialogPreview() {
    JellyTubeTheme {
        MelodyVolumeDialog(isShow = true, volume = 0.8f, onChange = {}, onChangeFinished = {}, onDismiss = {})
    }
}
