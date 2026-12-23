package com.kintmin.presentation.ui.chord_studio.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.chord_studio.ChordStudioScreen
import kotlinx.serialization.Serializable

@Serializable
object ChordStudioScreenRoute

fun NavController.navigateToChordStudioScreen(navOptions: NavOptions) = navigate(ChordStudioScreenRoute, navOptions)

fun NavGraphBuilder.chordStudioScreen(
    navigateToBack: () -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
) {
    composable<ChordStudioScreenRoute> {
        ChordStudioScreen(navigateToBack = navigateToBack, navigateToMelodyEdit = navigateToMelodyEdit)
    }
}
