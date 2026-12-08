package com.kintmin.presentation.ui.playlist_detail.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.kintmin.presentation.ui.playlist_detail.PlaylistDetailScreen
import kotlinx.serialization.Serializable

@Serializable
data class PlaylistDetailScreenRoute(
    val playlistId: Int,
    val focusAudioMediaId: Int? = null,
    val isBasePlaylist: Boolean = false,
)

fun NavController.navigateToPlaylistDetailScreen(
    playlistId: Int,
    focusAudioMediaId: Int? = null,
    navOptions: NavOptions,
    isBasePlaylist: Boolean = false,
) = navigate(PlaylistDetailScreenRoute(playlistId, focusAudioMediaId, isBasePlaylist), navOptions)

fun NavGraphBuilder.playlistDetail(
    navigateToBack: () -> Unit,
    navigateToAddAudioMediaScreen: (playlistId: Int, playlistName: String) -> Unit,
    navigateToPlaylistEditScreen: (playlistId: Int, focusAudioMediaId: Int?) -> Unit,
    navigateToAudioDetailScreen: (audioMediaId: Int) -> Unit,
    navigateToAudioEditScreen: (audioMediaId: Int) -> Unit,
    navigateToPlayerDetail: () -> Unit,
    navigateToListeningMode: () -> Unit,
) {
    composable<PlaylistDetailScreenRoute> { backStackEntry ->
        val route = backStackEntry.toRoute<PlaylistDetailScreenRoute>()
        PlaylistDetailScreen(
            playlistId = route.playlistId,
            navigateToBack = navigateToBack,
            navigateToAddAudioMediaScreen = navigateToAddAudioMediaScreen,
            navigateToPlaylistEditScreen = navigateToPlaylistEditScreen,
            navigateToAudioDetailScreen = navigateToAudioDetailScreen,
            navigateToAudioEditScreen = navigateToAudioEditScreen,
            navigateToPlayerDetail = navigateToPlayerDetail,
            navigateToListeningMode = navigateToListeningMode,
            focusAudioMediaId = route.focusAudioMediaId,
        )
    }
}
