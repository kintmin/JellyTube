package com.kintmin.presentation.ui.playlist_download.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.JellyTubeCardDefaults
import com.kintmin.presentation.designsystem.component.JellyTubeSelectionControlDefaults
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

@Composable
fun PlaylistDownloadSecretMoveView(
    titles: List<String>,
    moveSecretOnDevice: Boolean?,
    onSelect: (Boolean) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, colors = JellyTubeCardDefaults.cardColors()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("비밀 플레이리스트에 있는 곡 ${titles.size}곡", style = MaterialTheme.typography.titleSmall)
            titles.forEach {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Column(modifier = Modifier.selectableGroup()) {
                ChoiceRow(
                    isSelected = moveSecretOnDevice == false,
                    title = "비밀 플레이리스트에 남기기",
                    description = "이 재생목록에는 담지 않습니다.",
                    onClick = { onSelect(false) },
                )
                ChoiceRow(
                    isSelected = moveSecretOnDevice == true,
                    title = "이 재생목록으로 옮기기",
                    description = "비밀 플레이리스트에서 빠집니다.",
                    onClick = { onSelect(true) },
                )
            }
        }
    }
}

@Composable
private fun ChoiceRow(
    isSelected: Boolean,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(MaterialTheme.shapes.small)
            .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = isSelected,
            onClick = null,
            modifier = Modifier.padding(12.dp),
            colors = JellyTubeSelectionControlDefaults.radioButtonColors(),
        )
        Column(modifier = Modifier.padding(start = 4.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Preview
@Composable
private fun PlaylistDownloadSecretMoveViewPreview() {
    JellyTubeTheme {
        Surface {
            PlaylistDownloadSecretMoveView(titles = listOf("밤편지", "사랑이 지나가면"), moveSecretOnDevice = null, onSelect = {})
        }
    }
}
