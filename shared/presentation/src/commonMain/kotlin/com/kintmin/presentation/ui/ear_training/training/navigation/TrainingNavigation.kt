package com.kintmin.presentation.ui.ear_training.training.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.EarLessonTrack
import com.kintmin.presentation.ui.ear_training.training.TrainingScreen
import kotlinx.serialization.Serializable

@Serializable
object TrainingScreenRoute

fun NavController.navigateToTrainingScreen(navOptions: NavOptions) = navigate(TrainingScreenRoute, navOptions)

fun NavGraphBuilder.trainingScreen(
    navigateToBack: () -> Unit,
    navigateToTrack: (EarLessonTrack) -> Unit,
    navigateToExam: (stage: Int) -> Unit,
    navigateToCustomPracticeList: () -> Unit,
    navigateToStatistics: () -> Unit,
) {
    composable<TrainingScreenRoute> {
        TrainingScreen(
            navigateToBack = navigateToBack,
            navigateToTrack = navigateToTrack,
            navigateToExam = navigateToExam,
            navigateToCustomPracticeList = navigateToCustomPracticeList,
            navigateToStatistics = navigateToStatistics,
        )
    }
}
