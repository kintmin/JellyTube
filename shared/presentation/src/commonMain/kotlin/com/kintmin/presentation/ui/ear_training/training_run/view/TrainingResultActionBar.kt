package com.kintmin.presentation.ui.ear_training.training_run.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.ui.ear_training.common.ResultActionBar

/** 오늘의 연습에서는 남은 것으로 잇고, 하나만 골라 했으면 한 번 더 할 수 있다. */
@Composable
internal fun TrainingResultActionBar(
    isDaily: Boolean,
    nextTask: TrainingTask?,
    onClickLeave: () -> Unit,
    onClickNext: (TrainingTask) -> Unit,
    onClickRestart: () -> Unit,
) {
    when {
        nextTask != null -> ResultActionBar(
            secondaryText = "나가기",
            onClickSecondary = onClickLeave,
            primaryText = "다음 연습",
            onClickPrimary = { onClickNext(nextTask) },
        )

        isDaily -> BottomActionBar { BottomActionButton(text = "마치기", onClick = onClickLeave) }
        else -> ResultActionBar(
            secondaryText = "한 번 더",
            onClickSecondary = onClickRestart,
            primaryText = "마치기",
            onClickPrimary = onClickLeave,
        )
    }
}

@Preview
@Composable
private fun TrainingResultActionBarPreview() {
    JellyTubeTheme {
        TrainingResultActionBar(
            isDaily = true,
            nextTask = TrainingTask.Review(EarLesson.CHORD_TRIAD),
            onClickLeave = {},
            onClickNext = {},
            onClickRestart = {},
        )
    }
}
