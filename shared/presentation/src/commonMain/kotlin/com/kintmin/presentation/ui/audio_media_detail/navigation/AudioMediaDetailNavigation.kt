package com.kintmin.presentation.ui.audio_media_detail.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.audio_media_detail.AudioMediaDetailScreen
import kotlinx.serialization.Serializable

@Serializable
data class AudioMediaDetailScreenRoute(val audioMediaId: Int)

fun NavController.navigateToAudioMediaDetailScreen(
    audioMediaId: Int,
    navOptions: NavOptions,
) = navigate(AudioMediaDetailScreenRoute(audioMediaId), navOptions)

fun NavGraphBuilder.audioMediaDetailScreen(
    navigateToBack: () -> Unit,
    navigationToAudioMediaInformationEditScreen: (audioMediaId: Int) -> Unit,
    navigateToMainSearchTab: (url: String) -> Unit,
    navigateToPlaylistDetailScreen: (playlistId: Int, audioMediaId: Int) -> Unit,
    navigateToLyricsSearch: (
        audioMediaId: Int,
        query: String,
        durationSeconds: Double?,
        playbackDurationSeconds: Double?,
    ) -> Unit,
    navigateToLyricsViewer: (audioMediaId: Int) -> Unit,
    navigateToKaraokeSearch: (audioMediaId: Int, query: String) -> Unit,
    navigateToAudioEdit: (audioMediaId: Int) -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
    navigateToDeviceSave: (audioMediaId: Int) -> Unit,
    navigateToKaraokePitch: (audioMediaId: Int) -> Unit,
) {
    composable<AudioMediaDetailScreenRoute> { backStackEntry ->
        AudioMediaDetailScreen(
            navigateToBack = navigateToBack,
            navigationToAudioMediaInformationEditScreen = navigationToAudioMediaInformationEditScreen,
            navigateToMainSearchTab = navigateToMainSearchTab,
            navigateToPlaylistDetailScreen = navigateToPlaylistDetailScreen,
            navigateToLyricsSearch = navigateToLyricsSearch,
            navigateToLyricsViewer = navigateToLyricsViewer,
            navigateToKaraokeSearch = navigateToKaraokeSearch,
            navigateToAudioEdit = navigateToAudioEdit,
            navigateToMelodyEdit = navigateToMelodyEdit,
            navigateToDeviceSave = navigateToDeviceSave,
            navigateToKaraokePitch = navigateToKaraokePitch,
        )
    }
}
