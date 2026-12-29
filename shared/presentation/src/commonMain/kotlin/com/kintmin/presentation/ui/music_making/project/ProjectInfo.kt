package com.kintmin.presentation.ui.music_making.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.component.core.JellyTubeDropdownMenu
import com.kintmin.presentation.ui.music_making.MelodyProjectsIntent
import com.kintmin.presentation.ui.music_making.MelodyProjectsUiState

/** 프로젝트의 이름과 상태, 더보기. 카드와 목록 줄이 함께 쓴다. */
@Composable
internal fun ProjectInfo(
    project: MelodyProjectsUiState.Project,
    sendIntent: (MelodyProjectsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = project.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = project.playTime, style = MaterialTheme.typography.bodySmall)
                Text(text = project.changedDate, style = MaterialTheme.typography.bodySmall)
                project.songStatus?.let { Text(text = it, style = MaterialTheme.typography.bodySmall, maxLines = 1) }
            }
        }
        ProjectMoreMenu(project = project, sendIntent = sendIntent)
    }
}

private val MelodyProjectsUiState.Project.songStatus: String?
    get() = when {
        isSaving -> "곡으로 저장 중"
        !hasSong -> null
        isUnfinished -> "저장 후 고침"
        else -> "곡으로 저장함"
    }

@Composable
private fun ProjectMoreMenu(project: MelodyProjectsUiState.Project, sendIntent: (MelodyProjectsIntent) -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isExpanded = true }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "${project.name} 더보기",
                tint = JellyTubeTheme.colors.contentMuted,
            )
        }
        JellyTubeDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            DropdownMenuItem(
                text = { Text("이름 바꾸기") },
                onClick = {
                    isExpanded = false
                    sendIntent(MelodyProjectsIntent.OnClickRename(project))
                },
            )
            DropdownMenuItem(
                text = { Text("프로젝트 삭제") },
                enabled = !project.isSaving,
                colors = MenuDefaults.itemColors(textColor = JellyTubeTheme.colors.destructiveContent),
                onClick = {
                    isExpanded = false
                    sendIntent(MelodyProjectsIntent.OnClickDelete(project))
                },
            )
        }
    }
}

@Preview
@Composable
private fun ProjectInfoPreview() {
    JellyTubeTheme {
        Column {
            MelodyProjectsUiState.getMock().projectList.orEmpty().forEach { ProjectInfo(project = it, sendIntent = {}) }
        }
    }
}
