package com.kintmin.presentation.ui.melody_edit.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.melody_edit.MelodyEditScreen
import kotlinx.serialization.Serializable

@Serializable
data class MelodyEditScreenRoute(val projectId: Int)

fun NavController.navigateToMelodyEditScreen(
    projectId: Int,
    navOptions: NavOptions,
) = navigate(MelodyEditScreenRoute(projectId), navOptions)

fun NavGraphBuilder.melodyEditScreen(
    navigateToBack: () -> Unit,
) {
    composable<MelodyEditScreenRoute> {
        MelodyEditScreen(navigateToBack = navigateToBack)
    }
}
