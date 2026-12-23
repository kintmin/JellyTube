package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.presentation.component.core.JellyTubeDropdownMenu
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.label

private enum class EmptyLayerMenu { Source, Instrument }

/** 빈 레이어. 누르면 무엇을 놓을지 고르고, 음표를 찍는다면 이어서 악기를 고른다. */
@Composable
internal fun MelodyEmptyLayerRow(isAddingAudio: Boolean, sendIntent: (MelodyEditIntent) -> Unit) {
    var menu by remember { mutableStateOf<EmptyLayerMenu?>(null) }
    fun select(intent: MelodyEditIntent) {
        menu = null
        sendIntent(intent)
    }
    // 메뉴가 화면 끝에 붙지 않게 여백 안쪽에서 연다
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isAddingAudio) { menu = EmptyLayerMenu.Source }
            .padding(horizontal = 16.dp),
    ) {
        Row(modifier = Modifier.height(LAYER_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
            if (isAddingAudio) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = JellyTubeProgressIndicatorDefaults.color,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
            }
            Text(
                modifier = Modifier.padding(start = 12.dp),
                text = if (isAddingAudio) "음원을 가져오는 중" else "레이어 추가",
                style = MaterialTheme.typography.labelLarge,
            )
        }
        JellyTubeDropdownMenu(expanded = menu == EmptyLayerMenu.Source, onDismissRequest = { menu = null }) {
            MelodySourceMenuItems(
                onClickAppSong = { select(MelodyEditIntent.OnClickAppSong()) },
                onClickFile = { select(MelodyEditIntent.OnClickAudioFile()) },
            )
            DropdownMenuItem(text = { Text("음표 찍기") }, onClick = { menu = EmptyLayerMenu.Instrument })
        }
        JellyTubeDropdownMenu(expanded = menu == EmptyLayerMenu.Instrument, onDismissRequest = { menu = null }) {
            MelodyInstrument.entries.forEach { instrument ->
                DropdownMenuItem(
                    text = { Text(instrument.label) },
                    onClick = { select(MelodyEditIntent.OnAddLayer(instrument)) },
                )
            }
        }
    }
}

@Preview
@Composable
private fun MelodyEmptyLayerRowPreview() {
    JellyTubeTheme {
        MelodyEmptyLayerRow(isAddingAudio = false, sendIntent = {})
    }
}

@Preview
@Composable
private fun MelodyEmptyLayerRowAddingPreview() {
    JellyTubeTheme {
        MelodyEmptyLayerRow(isAddingAudio = true, sendIntent = {})
    }
}
