package com.kintmin.presentation.ui.ear_training.chord_kind_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.chord_kind_test.ChordKindTestScreen
import kotlinx.serialization.Serializable

@Serializable
object ChordKindTestScreenRoute

fun NavController.navigateToChordKindTestScreen(navOptions: NavOptions) = navigate(ChordKindTestScreenRoute, navOptions)

fun NavGraphBuilder.chordKindTestScreen(navigateToBack: () -> Unit) {
    composable<ChordKindTestScreenRoute> {
        ChordKindTestScreen(navigateToBack = navigateToBack)
    }
}
