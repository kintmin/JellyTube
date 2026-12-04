package com.kintmin.presentation.ui.player_detail.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.player_detail.PlayerDetailScreen
import kotlinx.serialization.Serializable

@Serializable
object PlayerDetailScreenRoute

fun NavController.navigateToPlayerDetailScreen(
    navOptions: NavOptions,
) = navigate(PlayerDetailScreenRoute, navOptions)

fun NavGraphBuilder.playerDetailScreen(
    navigateToBack: () -> Unit,
    navigateToAudioMediaDetail: (audioMediaId: Int) -> Unit,
    navigateToAudioMediaInformationEdit: (audioMediaId: Int) -> Unit,
    navigateToPlayingPlaylist: (playlistId: Int, audioMediaId: Int?) -> Unit,
    navigateToLyricsSearch: (
        audioMediaId: Int,
        query: String,
        durationSeconds: Double?,
        playbackDurationSeconds: Double?,
    ) -> Unit,
    navigateToLyricsViewer: (audioMediaId: Int) -> Unit,
    navigateToListeningMode: () -> Unit,
) {
    composable<PlayerDetailScreenRoute> {
        PlayerDetailScreen(
            navigateToBack = navigateToBack,
            navigateToAudioMediaDetail = navigateToAudioMediaDetail,
            navigateToAudioMediaInformationEdit = navigateToAudioMediaInformationEdit,
            navigateToPlayingPlaylist = navigateToPlayingPlaylist,
            navigateToLyricsSearch = navigateToLyricsSearch,
            navigateToLyricsViewer = navigateToLyricsViewer,
            navigateToListeningMode = navigateToListeningMode,
        )
    }
}
