package com.kintmin.presentation.ui.ear_training.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.rule.nextRhythmQuestion
import com.kintmin.presentation.ui.ear_training.common.soundingOutline
import com.kintmin.presentation.ui.ear_training.common.waterCardFill

internal val ARCADE_SAMPLE_MIN_HEIGHT = 48.dp

private val CELL_HEIGHT = 24.dp
private val CELL_GAP = 2.dp
private val BEAT_GAP = 6.dp

/** 골라 둔 게임이 묻는 소리. 칸을 채우는 게임은 소리가 나는 칸을 함께 보인다. */
@Composable
internal fun ArcadeSamplesView(data: ArcadeUiState, onClickSample: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        data.samples.forEachIndexed { index, sample ->
            SampleButton(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                text = sample.text,
                isPlaying = index == data.playingSample,
                onClick = { onClickSample(index) },
            ) {
                if (sample.rhythm == null) {
                    Text(text = sample.text, style = MaterialTheme.typography.labelLarge)
                } else {
                    RhythmCells(modifier = Modifier.weight(1f), rhythm = sample.rhythm, soundingCell = data.soundingCell)
                }
            }
        }
    }
}

@Composable
private fun SampleButton(
    text: String,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = JellyTubeTheme.colors
    Surface(
        modifier = modifier.semantics {
            contentDescription = "$text, 듣기"
            if (isPlaying) stateDescription = "재생 중, 누르면 멈춤"
        },
        onClick = onClick,
        shape = CircleShape,
        color = if (isPlaying) waterCardFill else Color.Transparent,
        contentColor = colors.overlayContent,
        border = if (isPlaying) BorderStroke(3.dp, colors.overlayContent) else BorderStroke(1.dp, colors.overlayContentMuted),
    ) {
        Row(
            modifier = Modifier.heightIn(min = ARCADE_SAMPLE_MIN_HEIGHT).padding(horizontal = 12.dp, vertical = 6.dp).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                modifier = Modifier.size(20.dp),
                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = null,
            )
            content()
        }
    }
}

/** 소리가 나는 칸만 켠 한 마디. 들려주는 동안에는 울린 데까지만 켠다. */
@Composable
private fun RhythmCells(rhythm: RhythmQuestion, soundingCell: Int?, modifier: Modifier = Modifier) {
    val hits = rhythm.answer.map { it.cell }
    val shape = MaterialTheme.shapes.extraSmall
    Row(modifier = modifier.height(CELL_HEIGHT), horizontalArrangement = Arrangement.spacedBy(BEAT_GAP)) {
        (0 until rhythm.cellCount).chunked(rhythm.cellsPerBeat).forEach { beat ->
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(CELL_GAP)) {
                beat.forEach { cell ->
                    val isLit = cell in hits && (soundingCell == null || cell <= soundingCell)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (isLit) MaterialTheme.colorScheme.tertiary else Color.Transparent, shape)
                            .border(1.dp, JellyTubeTheme.colors.overlayContentMuted, shape)
                            .soundingOutline(cell == soundingCell),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun ArcadeSamplesViewPreview() {
    JellyTubeTheme {
        Column {
            ArcadeSamplesView(data = ArcadeUiState.of(ArcadeGame.CADENCE).copy(playingSample = 0), onClickSample = {})
            ArcadeSamplesView(data = ArcadeUiState.of(ArcadeGame.MELODY_RHYTHM).copy(playingSample = 0, soundingCell = 4), onClickSample = {})
        }
    }
}

@Preview
@Composable
private fun SampleButtonPreview() {
    JellyTubeTheme { SampleButton(text = "완전히 끝난다", isPlaying = true, onClick = {}) { Text("완전히 끝난다") } }
}

@Preview
@Composable
private fun RhythmCellsPreview() {
    JellyTubeTheme {
        RhythmCells(rhythm = nextRhythmQuestion(RhythmTest.MELODY, EarTestLevel.BEGINNER, previous = null), soundingCell = null)
    }
}
