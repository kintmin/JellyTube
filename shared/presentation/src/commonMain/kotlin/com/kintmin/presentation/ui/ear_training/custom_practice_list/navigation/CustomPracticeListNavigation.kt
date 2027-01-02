package com.kintmin.presentation.ui.ear_training.custom_practice_list.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.custom_practice_list.CustomPracticeListScreen
import kotlinx.serialization.Serializable

@Serializable
object CustomPracticeListScreenRoute

fun NavController.navigateToCustomPracticeListScreen(navOptions: NavOptions) = navigate(CustomPracticeListScreenRoute, navOptions)

fun NavGraphBuilder.customPracticeListScreen(
    navigateToBack: () -> Unit,
    navigateToPracticeRun: (createdAtMillis: Long) -> Unit,
    navigateToPracticeEdit: (createdAtMillis: Long?) -> Unit,
) {
    composable<CustomPracticeListScreenRoute> {
        CustomPracticeListScreen(
            navigateToBack = navigateToBack,
            navigateToPracticeRun = navigateToPracticeRun,
            navigateToPracticeEdit = navigateToPracticeEdit,
        )
    }
}
