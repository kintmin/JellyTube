package com.kintmin.presentation.ui.ear_training.melody_chord_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.melody_chord_test.MelodyChordTestScreen
import kotlinx.serialization.Serializable

@Serializable
object MelodyChordTestScreenRoute

fun NavController.navigateToMelodyChordTestScreen(navOptions: NavOptions) = navigate(MelodyChordTestScreenRoute, navOptions)

fun NavGraphBuilder.melodyChordTestScreen(navigateToBack: () -> Unit) {
    composable<MelodyChordTestScreenRoute> {
        MelodyChordTestScreen(navigateToBack = navigateToBack)
    }
}
