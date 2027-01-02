package com.kintmin.presentation.ui.ear_training.exam_and_practice.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.exam_and_practice.ExamAndPracticeScreen
import kotlinx.serialization.Serializable

@Serializable
object ExamAndPracticeScreenRoute

fun NavController.navigateToExamAndPracticeScreen(navOptions: NavOptions) = navigate(ExamAndPracticeScreenRoute, navOptions)

fun NavGraphBuilder.examAndPracticeScreen(
    navigateToBack: () -> Unit,
    navigateToExam: (stage: Int) -> Unit,
    navigateToPracticeRun: (createdAtMillis: Long) -> Unit,
    navigateToPracticeEdit: (createdAtMillis: Long?) -> Unit,
) {
    composable<ExamAndPracticeScreenRoute> {
        ExamAndPracticeScreen(
            navigateToBack = navigateToBack,
            navigateToExam = navigateToExam,
            navigateToPracticeRun = navigateToPracticeRun,
            navigateToPracticeEdit = navigateToPracticeEdit,
        )
    }
}
