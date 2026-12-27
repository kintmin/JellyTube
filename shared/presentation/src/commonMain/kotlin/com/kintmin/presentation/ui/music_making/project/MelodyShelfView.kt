package com.kintmin.presentation.ui.music_making.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.ui.music_making.MelodyProjectsIntent
import com.kintmin.presentation.ui.music_making.MelodyProjectsUiState

/** 최근에 고친, 곡으로 저장하지 않은 프로젝트들. 앨범 그림 대신 레이어 배치를 그려 아직 곡이 아님을 보인다. */
@Composable
internal fun MelodyShelfView(
    uiState: MelodyProjectsUiState,
    sendIntent: (MelodyProjectsIntent) -> Unit,
    onClickSeeAll: () -> Unit,
) {
    ProjectDialogs(uiState = uiState, sendIntent = sendIntent)

    val projectList = uiState.unfinishedList.take(SHELF_LIMIT)
    if (projectList.isEmpty()) return
    Column {
        SectionHeader(
            text = "만드는 중인 음원",
            action = {
                TextButton(onClick = onClickSeeAll, colors = JellyTubeButtonColors.text()) { Text("전체보기") }
            },
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = screenHorizontalMargin),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = projectList, key = { it.id }) { project ->
                ProjectCard(project = project, sendIntent = sendIntent)
            }
        }
    }
}

@Composable
private fun ProjectCard(project: MelodyProjectsUiState.Project, sendIntent: (MelodyProjectsIntent) -> Unit) {
    OutlinedCard(
        modifier = Modifier.width(240.dp),
        shape = MaterialTheme.shapes.medium,
        onClick = { sendIntent(MelodyProjectsIntent.OnClickProject(project.id)) },
    ) {
        ScoreThumbnail(score = project.score, modifier = Modifier.fillMaxWidth().height(72.dp))
        ProjectInfo(modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), project = project, sendIntent = sendIntent)
    }
}

/** 같은 탭의 최근 추가된 곡과 같은 수다. */
private const val SHELF_LIMIT = 5

@Preview
@Composable
private fun MelodyShelfViewPreview() {
    JellyTubeTheme {
        MelodyShelfView(uiState = MelodyProjectsUiState.getMock(), sendIntent = {}, onClickSeeAll = {})
    }
}
