package com.kintmin.presentation.ui.ear_training.training.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.presentation.ui.ear_training.training.TrainingScreen
import kotlinx.serialization.Serializable

@Serializable
object TrainingScreenRoute

fun NavController.navigateToTrainingScreen(navOptions: NavOptions) = navigate(TrainingScreenRoute, navOptions)

fun NavGraphBuilder.trainingScreen(
    navigateToBack: () -> Unit,
    navigateToDailyTask: (TrainingTask) -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToPracticeRoom: () -> Unit,
    navigateToLesson: (EarLesson) -> Unit,
) {
    composable<TrainingScreenRoute> {
        TrainingScreen(
            navigateToBack = navigateToBack,
            navigateToDailyTask = navigateToDailyTask,
            navigateToWrongAnswerNote = navigateToWrongAnswerNote,
            navigateToPracticeRoom = navigateToPracticeRoom,
            navigateToLesson = navigateToLesson,
        )
    }
}
