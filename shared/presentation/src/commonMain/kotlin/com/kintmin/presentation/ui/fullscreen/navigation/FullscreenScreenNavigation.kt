package com.kintmin.presentation.ui.fullscreen.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.fullscreen.FullscreenScreen
import kotlinx.serialization.Serializable

@Serializable
object FullscreenScreenRoute

fun NavController.navigateToFullscreenScreen(
    navOptions: NavOptions,
) = navigate(FullscreenScreenRoute, navOptions)

fun NavGraphBuilder.fullscreenScreen(
    navigateToBack: () -> Unit,
) {
    composable<FullscreenScreenRoute> {
        FullscreenScreen(navigateToBack = navigateToBack)
    }
}
