package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunUiState.Phase
import com.kintmin.presentation.ui.ear_training.rhythm_test.RhythmGridView

/** 들은 리듬을 채우는 칸과, 채운 것으로 답하는 버튼. */
@Composable
internal fun ArcadeGridView(
    data: ArcadeRunUiState,
    question: ArcadeQuestion.Grid,
    sendIntent: (ArcadeRunIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = question.asked.state.copy(sounding = data.sounding)
    val isAsking = data.phase == Phase.ASKING
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RhythmGridView(
            question = state.question,
            isReady = data.phase == Phase.INTRO,
            isEditable = isAsking,
            markOf = state::markOf,
            soundingCells = state.soundingCells,
            onClickCell = { sendIntent(ArcadeRunIntent.OnClickCell(it)) },
        )
        // 답할 수 없는 동안에도 자리를 지킨다. 없애면 칸이 오르내린다.
        BottomActionButton(
            text = "확인",
            enabled = isAsking && state.canProceed,
            onClick = { sendIntent(ArcadeRunIntent.OnClickConfirm) },
        )
    }
}

@Preview
@Composable
private fun ArcadeGridViewPreview() {
    val data = ArcadeRunUiState.of(ArcadeGame.DRUM_RHYTHM).copy(phase = Phase.ASKING)
    JellyTubeTheme { ArcadeGridView(data = data, question = data.question as ArcadeQuestion.Grid, sendIntent = {}) }
}
