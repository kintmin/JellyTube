package com.kintmin.presentation.ui.karaoke_pitch_edit.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.karaoke_pitch_edit.KaraokePitchEditScreen
import kotlinx.serialization.Serializable

@Serializable
data class KaraokePitchEditScreenRoute(
    val audioMediaId: Int,
    /** 보기 화면에서 듣던 자리와 소리 크기를 이어받는다. 틀린 음을 들은 그 자리에서 고친다. */
    val positionMs: Long,
    val guideVolume: Float,
    val originalVolume: Float,
)

fun NavController.navigateToKaraokePitchEditScreen(
    route: KaraokePitchEditScreenRoute,
    navOptions: NavOptions,
) = navigate(route, navOptions)

fun NavGraphBuilder.karaokePitchEditScreen(
    navigateToBack: () -> Unit,
) {
    composable<KaraokePitchEditScreenRoute> {
        KaraokePitchEditScreen(
            navigateToBack = navigateToBack,
        )
    }
}
