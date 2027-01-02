package com.kintmin.presentation.ui.ear_training.training_run.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunScreen
import kotlinx.serialization.Serializable

/** 할 것은 나눠서 이름으로 나른다. 도메인 타입은 라우트 인자가 될 수 없다. [isDaily] 면 끝난 뒤 오늘의 연습에서 남은 것을 잇는다. */
@Serializable
data class TrainingRunScreenRoute(
    val modeName: String,
    val lessonName: String,
    val choices: List<String> = emptyList(),
    val isDaily: Boolean = false,
) {
    val task: TrainingTask
        get() = checkNotNull(TrainingTask.of(EarTrainingMode.valueOf(modeName), EarLesson.valueOf(lessonName), choices))
}

fun NavController.navigateToTrainingRunScreen(task: TrainingTask, isDaily: Boolean, navOptions: NavOptions) = navigate(
    TrainingRunScreenRoute(
        modeName = task.mode.name,
        lessonName = task.lesson.name,
        choices = (task as? TrainingTask.Pair)?.choices.orEmpty(),
        isDaily = isDaily,
    ),
    navOptions,
)

fun NavGraphBuilder.trainingRunScreen(
    navigateToBack: () -> Unit,
    navigateToNextTask: (TrainingTask) -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToShareCreature: (SeaCreatureGrowth) -> Unit,
) {
    composable<TrainingRunScreenRoute> {
        TrainingRunScreen(
            navigateToBack = navigateToBack,
            navigateToNextTask = navigateToNextTask,
            navigateToWrongAnswerNote = navigateToWrongAnswerNote,
            navigateToShareCreature = navigateToShareCreature,
        )
    }
}
