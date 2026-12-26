package com.kintmin.presentation.ui.ear_training.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.presentation.ui.ear_training.EarTrainingScreen
import kotlinx.serialization.Serializable

@Serializable
object EarTrainingScreenRoute

fun NavController.navigateToEarTrainingScreen(navOptions: NavOptions) = navigate(EarTrainingScreenRoute, navOptions)

fun NavGraphBuilder.earTrainingScreen(
    navigateToBack: () -> Unit,
    navigateToPitchTest: (PitchTest) -> Unit,
    navigateToIntervalTest: () -> Unit,
    navigateToChordKindTest: () -> Unit,
    navigateToCadenceTest: () -> Unit,
    navigateToBassLineTest: () -> Unit,
    navigateToProgressionTest: () -> Unit,
    navigateToMelodyChordTest: () -> Unit,
    navigateToMelodyVariationTest: () -> Unit,
    navigateToMelodyDictationTest: () -> Unit,
    navigateToMeterTest: () -> Unit,
    navigateToPolyrhythmTest: () -> Unit,
    navigateToRhythmTest: (RhythmTest) -> Unit,
) {
    composable<EarTrainingScreenRoute> {
        EarTrainingScreen(
            navigateToBack = navigateToBack,
            navigateToPitchTest = navigateToPitchTest,
            navigateToIntervalTest = navigateToIntervalTest,
            navigateToChordKindTest = navigateToChordKindTest,
            navigateToCadenceTest = navigateToCadenceTest,
            navigateToBassLineTest = navigateToBassLineTest,
            navigateToProgressionTest = navigateToProgressionTest,
            navigateToMelodyChordTest = navigateToMelodyChordTest,
            navigateToMelodyVariationTest = navigateToMelodyVariationTest,
            navigateToMelodyDictationTest = navigateToMelodyDictationTest,
            navigateToMeterTest = navigateToMeterTest,
            navigateToPolyrhythmTest = navigateToPolyrhythmTest,
            navigateToRhythmTest = navigateToRhythmTest,
        )
    }
}
