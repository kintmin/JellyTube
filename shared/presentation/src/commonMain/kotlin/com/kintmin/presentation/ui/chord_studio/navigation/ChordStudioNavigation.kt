package com.kintmin.presentation.ui.chord_studio.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.kintmin.presentation.ui.chord_studio.ChordStudioScreen
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.StartingPoint
import kotlinx.serialization.Serializable

/** [startsFromTheme] 이 아니면 화음 하나에서 시작한다. */
@Serializable
data class ChordStudioScreenRoute(val startsFromTheme: Boolean)

fun NavController.navigateToChordStudioScreen(startsFromTheme: Boolean, navOptions: NavOptions) =
    navigate(ChordStudioScreenRoute(startsFromTheme), navOptions)

fun NavGraphBuilder.chordStudioScreen(
    navigateToBack: () -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
) {
    composable<ChordStudioScreenRoute> { backStackEntry ->
        ChordStudioScreen(
            startingPoint = if (backStackEntry.toRoute<ChordStudioScreenRoute>().startsFromTheme) StartingPoint.THEME else StartingPoint.CHORD,
            navigateToBack = navigateToBack,
            navigateToMelodyEdit = navigateToMelodyEdit,
        )
    }
}
