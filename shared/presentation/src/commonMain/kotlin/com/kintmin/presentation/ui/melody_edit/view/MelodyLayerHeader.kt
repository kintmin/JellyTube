package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.melody_studio.model.MelodyLayer
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.presentation.component.core.JellyTubeDropdownMenu
import com.kintmin.presentation.ui.melody_edit.MelodyEditIntent
import com.kintmin.presentation.ui.melody_edit.MelodyEditUiState
import com.kintmin.presentation.ui.melody_edit.dialog.MelodyVolumeDialog

/** 레이어의 이름과 그 레이어에 하는 일. */
@Composable
internal fun MelodyLayerHeader(
    index: Int,
    layer: MelodyLayer,
    title: String,
    isSelected: Boolean,
    sendIntent: (MelodyEditIntent) -> Unit,
) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    var isVolumeShown by remember { mutableStateOf(false) }
    fun select(action: () -> Unit) {
        isMenuExpanded = false
        action()
    }
    MelodyVolumeDialog(
        isShow = isVolumeShown,
        volume = layer.volume,
        onChange = { sendIntent(MelodyEditIntent.OnChangeVolume(index, it)) },
        onChangeFinished = { sendIntent(MelodyEditIntent.OnGrabEnded) },
        onDismiss = { isVolumeShown = false },
    )
    Row(
        modifier = Modifier
            .width(LAYER_HEADER_WIDTH)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .background(if (isSelected) JellyTubeTheme.colors.selectedFill else Color.Transparent)
            .clickable(onClickLabel = "레이어 고치기") { sendIntent(MelodyEditIntent.OnOpenLayer(index)) }
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (layer.isMuted) {
            Icon(
                modifier = Modifier.padding(end = 4.dp).size(16.dp),
                imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = "음소거됨",
            )
        }
        Text(
            modifier = Modifier.weight(1f),
            text = title,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Box {
            IconButton(onClick = { isMenuExpanded = true }) {
                Icon(imageVector = Icons.Rounded.MoreVert, contentDescription = "$title 더보기")
            }
            JellyTubeDropdownMenu(expanded = isMenuExpanded, onDismissRequest = { isMenuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text(if (layer.isMuted) "음소거 해제" else "음소거") },
                    onClick = { select { sendIntent(MelodyEditIntent.OnToggleMute(index)) } },
                )
                DropdownMenuItem(text = { Text("소리 크기") }, onClick = { select { isVolumeShown = true } })
                if (layer is MelodyNoteLayer) {
                    DropdownMenuItem(
                        text = { Text("변주") },
                        enabled = layer.notes.isNotEmpty(),
                        onClick = { select { sendIntent(MelodyEditIntent.OnClickVaryLayer(index)) } },
                    )
                }
                DropdownMenuItem(
                    text = { Text("레이어 삭제") },
                    colors = MenuDefaults.itemColors(textColor = JellyTubeTheme.colors.destructiveContent),
                    onClick = { select { sendIntent(MelodyEditIntent.OnDeleteLayer(index)) } },
                )
            }
        }
    }
}

@Preview
@Composable
private fun MelodyLayerHeaderPreview() {
    JellyTubeTheme {
        val data = MelodyEditUiState.getMock()
        Box(modifier = Modifier.height(LAYER_HEIGHT)) {
            MelodyLayerHeader(index = 0, layer = data.score.layers[0], title = "멜로디", isSelected = true, sendIntent = {})
        }
    }
}
