package com.kintmin.presentation.ui.ear_training.absolute_pitch.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.absolute_pitch.AbsolutePitchScreen
import kotlinx.serialization.Serializable

@Serializable
object AbsolutePitchScreenRoute

fun NavController.navigateToAbsolutePitchScreen(navOptions: NavOptions) = navigate(AbsolutePitchScreenRoute, navOptions)

fun NavGraphBuilder.absolutePitchScreen(navigateToBack: () -> Unit) {
    composable<AbsolutePitchScreenRoute> {
        AbsolutePitchScreen(navigateToBack = navigateToBack)
    }
}
