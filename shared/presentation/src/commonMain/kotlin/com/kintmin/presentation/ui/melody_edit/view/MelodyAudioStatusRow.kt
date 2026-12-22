package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.JellyTubeDropdownMenu
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.material.MelodyAudioProblem

/** 음원이 온전히 들리지 않으면 그 이유와 고칠 길을, 아니면 조각을 다루는 법을 알린다. */
@Composable
internal fun MelodyAudioStatusRow(
    problem: MelodyAudioProblem?,
    layerIndex: Int?,
    isAddingAudio: Boolean,
    sendIntent: (MelodyEditIntent) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = when {
                isAddingAudio -> "음원을 가져오는 중입니다"
                problem != null -> problem.message
                else -> "조각을 꾹 눌러 옮기고, 고른 조각의 끝을 끌어 길이를 바꿉니다"
            },
            style = MaterialTheme.typography.bodySmall,
        )
        when (problem) {
            MelodyAudioProblem.Disconnected -> ReconnectButton(enabled = !isAddingAudio, layerIndex = layerIndex, sendIntent = sendIntent)

            MelodyAudioProblem.Shortened -> OutlinedButton(
                colors = JellyTubeButtonColors.secondary(),
                onClick = { sendIntent(MelodyEditIntent.OnClickFitToSource) },
            ) {
                Text("길이에 맞추기")
            }

            MelodyAudioProblem.Preparing, MelodyAudioProblem.OutOfSpace, null -> Unit
        }
    }
}

@Composable
private fun ReconnectButton(enabled: Boolean, layerIndex: Int?, sendIntent: (MelodyEditIntent) -> Unit) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    fun select(intent: MelodyEditIntent) {
        isMenuExpanded = false
        sendIntent(intent)
    }
    Box {
        OutlinedButton(enabled = enabled, colors = JellyTubeButtonColors.secondary(), onClick = { isMenuExpanded = true }) {
            Text("다시 고르기")
        }
        JellyTubeDropdownMenu(expanded = isMenuExpanded, onDismissRequest = { isMenuExpanded = false }) {
            MelodySourceMenuItems(
                onClickAppSong = { select(MelodyEditIntent.OnClickAppSong(layerIndex)) },
                onClickFile = { select(MelodyEditIntent.OnClickAudioFile(layerIndex)) },
            )
        }
    }
}

@Preview
@Composable
private fun MelodyAudioStatusRowPreview() {
    JellyTubeTheme {
        MelodyAudioStatusRow(problem = MelodyAudioProblem.Disconnected, layerIndex = 0, isAddingAudio = false, sendIntent = {})
    }
}
