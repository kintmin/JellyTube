package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.JellyTubeDropdownMenu
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.material.MelodyAudioProblem

/** 음원이 온전히 들리지 않을 때 고치는 버튼. 기다리면 되는 것에는 버튼이 없다. */
@Composable
internal fun MelodyAudioFixButton(
    problem: MelodyAudioProblem?,
    layerIndex: Int?,
    isAddingAudio: Boolean,
    sendIntent: (MelodyEditIntent) -> Unit,
) {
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
private fun MelodyAudioFixButtonPreview() {
    JellyTubeTheme {
        MelodyAudioFixButton(problem = MelodyAudioProblem.Disconnected, layerIndex = 0, isAddingAudio = false, sendIntent = {})
    }
}
