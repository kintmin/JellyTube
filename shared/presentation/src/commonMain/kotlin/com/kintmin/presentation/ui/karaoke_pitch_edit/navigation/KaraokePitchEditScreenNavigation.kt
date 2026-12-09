package com.kintmin.presentation.ui.karaoke_pitch_edit.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.karaoke_pitch_edit.KaraokePitchEditScreen
import kotlinx.serialization.Serializable

@Serializable
data class KaraokePitchEditScreenRoute(val audioMediaId: Int)

fun NavController.navigateToKaraokePitchEditScreen(
    audioMediaId: Int,
    navOptions: NavOptions,
) = navigate(KaraokePitchEditScreenRoute(audioMediaId), navOptions)

fun NavGraphBuilder.karaokePitchEditScreen(
    navigateToBack: () -> Unit,
) {
    composable<KaraokePitchEditScreenRoute> {
        KaraokePitchEditScreen(
            navigateToBack = navigateToBack,
        )
    }
}
