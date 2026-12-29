package com.kintmin.presentation.ui.music_making.project

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.component.ScoreThumbnail
import com.kintmin.presentation.ui.music_making.MelodyProjectsIntent
import com.kintmin.presentation.ui.music_making.MelodyProjectsUiState

@Composable
internal fun ProjectRow(
    project: MelodyProjectsUiState.Project,
    sendIntent: (MelodyProjectsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(project.id, project.changedTime) {
        sendIntent(MelodyProjectsIntent.OnShowProject(project.id, project.changedTime))
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { sendIntent(MelodyProjectsIntent.OnClickProject(project.id)) }
            .padding(start = screenHorizontalMargin, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScoreThumbnail(score = project.score, modifier = Modifier.size(width = 88.dp, height = 52.dp).clip(MaterialTheme.shapes.small))
        ProjectInfo(modifier = Modifier.weight(1f), project = project, sendIntent = sendIntent)
    }
}

@Preview
@Composable
private fun ProjectRowPreview() {
    JellyTubeTheme {
        Column {
            MelodyProjectsUiState.getMock().projectList.orEmpty().forEach { ProjectRow(project = it, sendIntent = {}) }
        }
    }
}
