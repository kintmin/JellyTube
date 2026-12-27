package com.kintmin.presentation.ui.my_music.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.listen_history.model.ListenedAudioMediaKind
import com.kintmin.presentation.ui.my_music.MyMusicScreen
import kotlinx.serialization.Serializable

@Serializable
object MyMusicScreenRoute

fun NavController.navigateToMyMusicScreen(navOptions: NavOptions) = navigate(MyMusicScreenRoute, navOptions)

fun NavGraphBuilder.myMusicScreen(
    navigateToBack: () -> Unit,
    navigateToAudioMediaList: (ListenedAudioMediaKind) -> Unit,
    navigateToYearInListening: () -> Unit,
) {
    composable<MyMusicScreenRoute> {
        MyMusicScreen(
            navigateToBack = navigateToBack,
            navigateToAudioMediaList = navigateToAudioMediaList,
            navigateToYearInListening = navigateToYearInListening,
        )
    }
}
