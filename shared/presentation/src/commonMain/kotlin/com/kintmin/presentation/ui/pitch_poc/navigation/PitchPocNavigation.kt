package com.kintmin.presentation.ui.pitch_poc.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.pitch_poc.PitchPocScreen
import kotlinx.serialization.Serializable

@Serializable
data class PitchPocScreenRoute(val audioMediaId: Int)

fun NavController.navigateToPitchPocScreen(
    audioMediaId: Int,
    navOptions: NavOptions,
) = navigate(PitchPocScreenRoute(audioMediaId), navOptions)

fun NavGraphBuilder.pitchPocScreen(
    navigateToBack: () -> Unit,
) {
    composable<PitchPocScreenRoute> {
        PitchPocScreen(navigateToBack = navigateToBack)
    }
}
