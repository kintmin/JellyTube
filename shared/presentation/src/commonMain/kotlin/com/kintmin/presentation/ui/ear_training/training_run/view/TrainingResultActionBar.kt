package com.kintmin.presentation.ui.ear_training.training_run.view

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionBarDefaults
import com.kintmin.presentation.component.core.BottomActionButton

/** 오늘의 연습에서는 남은 것으로 잇고, 하나만 골라 했으면 한 번 더 할 수 있다. */
@Composable
internal fun TrainingResultActionBar(
    isDaily: Boolean,
    nextTask: TrainingTask?,
    onClickLeave: () -> Unit,
    onClickNext: (TrainingTask) -> Unit,
    onClickRestart: () -> Unit,
) {
    BottomActionBar {
        when {
            nextTask != null -> {
                SecondaryActionButton(text = "나가기", onClick = onClickLeave)
                BottomActionButton(modifier = Modifier.weight(1f), text = "다음 연습", onClick = { onClickNext(nextTask) })
            }

            isDaily -> BottomActionButton(text = "마치기", onClick = onClickLeave)
            else -> {
                SecondaryActionButton(text = "한 번 더", onClick = onClickRestart)
                BottomActionButton(modifier = Modifier.weight(1f), text = "마치기", onClick = onClickLeave)
            }
        }
    }
}

@Composable
private fun SecondaryActionButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        modifier = Modifier.padding(end = 8.dp).height(BottomActionBarDefaults.buttonHeight),
        shape = BottomActionBarDefaults.buttonShape,
        // 내용이 이 아래까지 스크롤되므로 비치면 글자가 겹쳐 읽을 수 없다.
        colors = JellyTubeButtonColors.secondary().copy(containerColor = MaterialTheme.colorScheme.background),
        onClick = onClick,
    ) {
        Text(text = text, maxLines = 1)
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

@Preview
@Composable
private fun SecondaryActionButtonPreview() {
    JellyTubeTheme { SecondaryActionButton(text = "한 번 더", onClick = {}) }
}
