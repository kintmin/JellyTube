package com.kintmin.presentation.ui.music_making.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.music_making.MusicMakingScreen
import kotlinx.serialization.Serializable

@Serializable
object MusicMakingScreenRoute

fun NavController.navigateToMusicMakingScreen(navOptions: NavOptions) = navigate(MusicMakingScreenRoute, navOptions)

fun NavGraphBuilder.musicMakingScreen(
    navigateToBack: () -> Unit,
    navigateToChordStudio: (startsFromTheme: Boolean) -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
) {
    composable<MusicMakingScreenRoute> {
        MusicMakingScreen(
            navigateToBack = navigateToBack,
            navigateToChordStudio = navigateToChordStudio,
            navigateToMelodyEdit = navigateToMelodyEdit,
        )
    }
}
