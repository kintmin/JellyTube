package com.kintmin.presentation.ui.ear_training.choice_exam_run.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.ui.ear_training.choice_exam_run.ChoiceExamRunScreen
import kotlinx.serialization.Serializable

@Serializable
data class ChoiceExamRunScreenRoute(val stage: Int)

fun NavController.navigateToChoiceExamRunScreen(stage: Int, navOptions: NavOptions) = navigate(ChoiceExamRunScreenRoute(stage), navOptions)

fun NavGraphBuilder.choiceExamRunScreen(navigateToBack: () -> Unit, navigateToShareCreature: (SeaCreatureGrowth) -> Unit) {
    composable<ChoiceExamRunScreenRoute> {
        ChoiceExamRunScreen(navigateToBack = navigateToBack, navigateToShareCreature = navigateToShareCreature)
    }
}
