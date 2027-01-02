package com.kintmin.presentation.ui.ear_training.custom_practice_run.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.ui.ear_training.custom_practice_run.CustomPracticeRunScreen
import kotlinx.serialization.Serializable

/** [createdAtMillis] 는 풀 연습이다. */
@Serializable
data class CustomPracticeRunScreenRoute(val createdAtMillis: Long)

fun NavController.navigateToCustomPracticeRunScreen(createdAtMillis: Long, navOptions: NavOptions) =
    navigate(CustomPracticeRunScreenRoute(createdAtMillis), navOptions)

fun NavGraphBuilder.customPracticeRunScreen(navigateToBack: () -> Unit, navigateToShareCreature: (SeaCreatureGrowth) -> Unit) {
    composable<CustomPracticeRunScreenRoute> {
        CustomPracticeRunScreen(navigateToBack = navigateToBack, navigateToShareCreature = navigateToShareCreature)
    }
}
