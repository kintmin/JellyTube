package com.kintmin.presentation.ui.melody_edit.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeChipDefaults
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
fun MelodyTempoDialog(
    isShow: Boolean,
    bpm: Int,
    beatsPerBar: Int,
    onDismiss: () -> Unit,
    onConfirm: (bpm: Int, beatsPerBar: Int) -> Unit,
) {
    JellyTubeDialog(showDialog = isShow, onDismiss = onDismiss) {
        var edited by remember { mutableIntStateOf(bpm) }
        var editedBeats by remember { mutableIntStateOf(beatsPerBar) }
        val tapTempo = remember { TapTempo() }
        val openedAt = remember { TimeSource.Monotonic.markNow() }

        DialogColumn(title = "빠르기와 박자", modifier = Modifier.verticalScroll(rememberScrollState())) {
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
            Text(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                text = "한 마디",
                style = MaterialTheme.typography.labelMedium,
            )
            FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MelodyScore.BEATS_PER_BAR_OPTIONS.forEach { beats ->
                    FilterChip(
                        selected = beats == editedBeats,
                        onClick = { editedBeats = beats },
                        label = { Text("${beats}박") },
                        colors = JellyTubeChipDefaults.filterChipColors(),
                    )
                }
            }
            Text(
                text = when (editedBeats) {
                    3 -> "3/4박. 왈츠처럼 셋씩 셉니다."
                    5 -> "5/4박. 셋과 둘로 묶어 셉니다."
                    7 -> "7/8박. 8분음표로 둘, 둘, 셋을 셉니다."
                    else -> "4/4박. 대부분의 노래가 넷씩 셉니다."
                },
                style = MaterialTheme.typography.bodySmall,
                color = JellyTubeTheme.colors.contentMuted,
            )
            DialogButtonRow(
                dismissText = "취소",
                onDismiss = onDismiss,
                confirmText = "적용",
                onConfirm = { onConfirm(edited, editedBeats) },
            )
        }
    }
}

@Preview
@Composable
private fun MelodyTempoDialogPreview() {
    JellyTubeTheme {
        MelodyTempoDialog(isShow = true, bpm = 120, beatsPerBar = 3, onDismiss = {}, onConfirm = { _, _ -> })
    }
}
