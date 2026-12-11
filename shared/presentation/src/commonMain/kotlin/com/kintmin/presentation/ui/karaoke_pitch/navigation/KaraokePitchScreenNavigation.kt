package com.kintmin.presentation.ui.karaoke_pitch.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.karaoke_pitch.KaraokePitchScreen
import com.kintmin.presentation.ui.karaoke_pitch_edit.navigation.KaraokePitchEditScreenRoute
import kotlinx.serialization.Serializable

@Serializable
data class KaraokePitchScreenRoute(val audioMediaId: Int)

fun NavController.navigateToKaraokePitchScreen(
    audioMediaId: Int,
    navOptions: NavOptions,
) = navigate(KaraokePitchScreenRoute(audioMediaId), navOptions)

fun NavGraphBuilder.karaokePitchScreen(
    navigateToBack: () -> Unit,
    navigateToNoteEdit: (KaraokePitchEditScreenRoute) -> Unit,
) {
    composable<KaraokePitchScreenRoute> {
        KaraokePitchScreen(
            navigateToBack = navigateToBack,
            navigateToNoteEdit = navigateToNoteEdit,
        )
    }
}
