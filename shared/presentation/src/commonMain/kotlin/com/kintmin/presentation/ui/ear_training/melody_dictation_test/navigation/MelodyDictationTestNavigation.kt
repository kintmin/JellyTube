package com.kintmin.presentation.ui.ear_training.melody_dictation_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestScreen
import kotlinx.serialization.Serializable

@Serializable
object MelodyDictationTestScreenRoute

fun NavController.navigateToMelodyDictationTestScreen(navOptions: NavOptions) = navigate(MelodyDictationTestScreenRoute, navOptions)

fun NavGraphBuilder.melodyDictationTestScreen(navigateToBack: () -> Unit) {
    composable<MelodyDictationTestScreenRoute> {
        MelodyDictationTestScreen(navigateToBack = navigateToBack)
    }
}
