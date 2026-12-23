package com.kintmin.presentation.ui.audio_add.melody_shelf

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedCard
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
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.component.core.JellyTubeDropdownMenu
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.dialog.MelodyNameDialog
import com.kintmin.presentation.component.drawLayerClips
import com.kintmin.presentation.component.drawLayerNotes

/** 곡으로 저장하지 않은 프로젝트들. 앨범 그림 대신 레이어 배치를 그려 아직 곡이 아님을 보인다. */
@Composable
internal fun MelodyShelfView(
    uiState: MelodyShelfUiState,
    sendIntent: (MelodyShelfIntent) -> Unit,
) {
    MelodyNameDialog(
        initialName = uiState.nameDialog?.initialName,
        isNew = uiState.nameDialog?.projectId == null,
        onDismiss = { sendIntent(MelodyShelfIntent.OnDismissNameDialog) },
        onConfirm = { sendIntent(MelodyShelfIntent.OnConfirmName(it)) },
    )
    JellyTubeConfirmDialog(
        showDialog = uiState.projectToDelete != null,
        title = "프로젝트 삭제",
        // 이름이 사용자 입력이라 조사를 붙이면 받침에서 비문이 된다.
        message = "'${uiState.projectToDelete?.name.orEmpty()}' 프로젝트를 지웁니다.\n찍은 음표가 모두 사라지고 되돌릴 수 없습니다.",
        confirmText = "삭제",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = { sendIntent(MelodyShelfIntent.OnConfirmDelete) },
        onDismiss = { sendIntent(MelodyShelfIntent.OnDismissDeleteDialog) },
    )

    if (uiState.projectList.isEmpty()) return
    Column {
        SectionHeader(text = "만드는 중인 음원")
        LazyRow(
            contentPadding = PaddingValues(horizontal = screenHorizontalMargin),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items = uiState.projectList, key = { it.id }) { project ->
                ProjectCard(project = project, sendIntent = sendIntent)
            }
        }
    }
}

@Composable
private fun ProjectCard(project: MelodyShelfUiState.Project, sendIntent: (MelodyShelfIntent) -> Unit) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    OutlinedCard(
        modifier = Modifier.width(240.dp),
        shape = MaterialTheme.shapes.medium,
        onClick = { sendIntent(MelodyShelfIntent.OnClickProject(project.id)) },
    ) {
        ScoreThumbnail(score = project.score, modifier = Modifier.fillMaxWidth().height(72.dp))
        Row(modifier = Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text = project.playTime, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = if (project.isSaving) "곡으로 저장 중" else project.changedDate,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Box {
                IconButton(onClick = { isMenuExpanded = true }) {
                    Icon(imageVector = Icons.Rounded.MoreVert, contentDescription = "${project.name} 더보기")
                }
                JellyTubeDropdownMenu(expanded = isMenuExpanded, onDismissRequest = { isMenuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("이름 바꾸기") },
                        onClick = {
                            isMenuExpanded = false
                            sendIntent(MelodyShelfIntent.OnClickRename(project))
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("프로젝트 삭제") },
                        enabled = !project.isSaving,
                        colors = MenuDefaults.itemColors(textColor = JellyTubeTheme.colors.destructiveContent),
                        onClick = {
                            isMenuExpanded = false
                            sendIntent(MelodyShelfIntent.OnClickDelete(project))
                        },
                    )
                }
            }
        }
    }
}

/** 레이어를 위에서부터 한 줄씩, 곡 전체가 폭에 들어오게 그린다. */
@Composable
private fun ScoreThumbnail(score: MelodyScore, modifier: Modifier = Modifier) {
    val colors = JellyTubeTheme.colors
    Canvas(modifier = modifier.background(colors.subtleFill)) {
        val endMs = maxOf(score.endMs, score.msOf(MelodyScore.TICKS_PER_BAR))
        val laneHeight = size.height / score.layers.size.coerceAtLeast(MIN_LANES)
        score.layers.forEachIndexed { index, layer ->
            val top = laneHeight * index
            when (layer) {
                is MelodyNoteLayer ->
                    drawLayerNotes(layer, colors.accentMid, { tick -> size.width * score.msOf(tick) / endMs }, top, laneHeight)

                is MelodyAudioLayer ->
                    drawLayerClips(layer, colors.accentMid, { ms -> size.width * ms / endMs }, top, laneHeight)
            }
        }
    }
}

/** 레이어가 하나뿐일 때 음표 하나가 칸 전체만큼 굵어지지 않게 한다. */
private const val MIN_LANES = 3

@Preview
@Composable
private fun MelodyShelfViewPreview() {
    val score = MelodyScore(
        layers = listOf(
            MelodyNoteLayer(MelodyInstrument.LEAD, listOf(64, 67, 69, 67).mapIndexed { i, midi -> MelodyNote(i * 480, 480, midi) }),
            MelodyNoteLayer(MelodyInstrument.BASS, listOf(MelodyNote(0, 960, 40), MelodyNote(960, 960, 45))),
            MelodyAudioLayer.initial(MelodyMaterial.AppAudio(1), durationMs = 1_500),
        ),
    )
    JellyTubeTheme {
        MelodyShelfView(
            uiState = MelodyShelfUiState(
                projectList = listOf(
                    MelodyShelfUiState.Project(1, "새 멜로디 1", score, "00:02", "오늘"),
                    MelodyShelfUiState.Project(2, "비 오는 날", score, "00:02", "어제", isSaving = true),
                ),
            ),
            sendIntent = {},
        )
    }
}
