package com.kintmin.presentation.ui.ear_training.practice_room.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.practice_room.PracticeRoomScreen
import kotlinx.serialization.Serializable

@Serializable
object PracticeRoomScreenRoute

fun NavController.navigateToPracticeRoomScreen(navOptions: NavOptions) = navigate(PracticeRoomScreenRoute, navOptions)

fun NavGraphBuilder.practiceRoomScreen(
    navigateToBack: () -> Unit,
    navigateToPracticeRun: (createdAtMillis: Long) -> Unit,
    navigateToPracticeEdit: (createdAtMillis: Long?) -> Unit,
    navigateToExam: (stage: Int) -> Unit,
    navigateToStatistics: () -> Unit,
) {
    composable<PracticeRoomScreenRoute> {
        PracticeRoomScreen(
            navigateToBack = navigateToBack,
            navigateToPracticeRun = navigateToPracticeRun,
            navigateToPracticeEdit = navigateToPracticeEdit,
            navigateToExam = navigateToExam,
            navigateToStatistics = navigateToStatistics,
        )
    }
}
