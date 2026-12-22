package com.kintmin.presentation.ui.melody_edit.dialog

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.rule.TapTempo
import com.kintmin.presentation.component.core.JellyTubeSlider
import com.kintmin.presentation.component.core.dialog.DialogButtonRow
import com.kintmin.presentation.component.core.dialog.DialogColumn
import com.kintmin.presentation.component.core.dialog.JellyTubeDialog
import kotlin.math.roundToInt
import kotlin.time.TimeSource

@Composable
fun MelodyBpmDialog(
    isShow: Boolean,
    bpm: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    JellyTubeDialog(showDialog = isShow, onDismiss = onDismiss) {
        var edited by remember { mutableIntStateOf(bpm) }
        val tapTempo = remember { TapTempo() }
        val openedAt = remember { TimeSource.Monotonic.markNow() }

        DialogColumn(title = "빠르기") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { edited = (edited - 1).coerceIn(MelodyScore.BPM_RANGE) }) {
                    Icon(imageVector = Icons.Rounded.Remove, contentDescription = "느리게")
                }
                Text(text = "BPM $edited", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { edited = (edited + 1).coerceIn(MelodyScore.BPM_RANGE) }) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "빠르게")
                }
            }
            JellyTubeSlider(
                value = edited.toFloat(),
                onValueChange = { edited = it.roundToInt() },
                valueRange = MelodyScore.BPM_RANGE.first.toFloat()..MelodyScore.BPM_RANGE.last.toFloat(),
            )
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                colors = JellyTubeButtonColors.secondary(),
                onClick = { tapTempo.tap(openedAt.elapsedNow().inWholeMilliseconds)?.let { edited = it } },
            ) {
                Text("박자에 맞춰 두드리기")
            }
            DialogButtonRow(
                dismissText = "취소",
                onDismiss = onDismiss,
                confirmText = "적용",
                onConfirm = { onConfirm(edited) },
            )
        }
    }
}

@Preview
@Composable
private fun MelodyBpmDialogPreview() {
    JellyTubeTheme {
        MelodyBpmDialog(isShow = true, bpm = 120, onDismiss = {}, onConfirm = {})
    }
}
