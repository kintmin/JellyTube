package com.kintmin.presentation.ui.main.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.presentation.navigation.EnumNavType
import com.kintmin.presentation.ui.main.MainScreen
import com.kintmin.presentation.ui.main.MainTabItem
import kotlinx.serialization.Serializable
import kotlin.reflect.KType
import kotlin.reflect.typeOf

@Serializable
data class MainScreenRoute(
    val tabItem: MainTabItem,
    val searchUrl: String? = null,
    val hintSecretPlaylistEntry: Boolean = false,
)

internal val mainScreenTypeMap: Map<KType, NavType<*>> =
    mapOf(typeOf<MainTabItem>() to EnumNavType(MainTabItem.entries))

fun NavController.navigateToMainScreen(
    tabItem: MainTabItem,
    navOptions: NavOptions,
    searchUrl: String? = null,
) = navigate(MainScreenRoute(tabItem, searchUrl), navOptions)

fun NavGraphBuilder.mainScreen(
    navigateToPlaylistDetail: (playlistId: Int, isBasePlaylist: Boolean) -> Unit,
    navigateToPlaylistEdit: (playlistId: Int) -> Unit,
    navigateToPlaylistAdd: (playlistId: Int, playlistName: String) -> Unit,
    navigateToSetting: () -> Unit,
    navigateToSecretPlaylist: () -> Unit,
    navigateToPlayerDetail: () -> Unit,
    navigateToPlaylistDownload: (url: String) -> Unit,
    navigateToFileShareReceive: () -> Unit,
    navigateToDataMigrationShare: () -> Unit,
    navigateToChordStudio: (startsFromTheme: Boolean) -> Unit,
    navigateToSeaCreature: (SeaCreatureGrowth) -> Unit,
    navigateToArcade: () -> Unit,
    navigateToArcadeRun: () -> Unit,
    navigateToAbsolutePitch: () -> Unit,
    navigateToDailyTask: (TrainingTask) -> Unit,
    navigateToTraining: () -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToExamAndPractice: () -> Unit,
    navigateToPlaylistTrack: (playlistId: Int, audioMediaId: Int, isBasePlaylist: Boolean) -> Unit,
    navigateToLyricsEdit: (audioMediaId: Int) -> Unit,
    navigateToAudioEdit: (audioMediaId: Int) -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
    navigateToThumbnailEdit: (audioMediaId: Int) -> Unit,
    navigateToBackupRestore: () -> Unit,
    navigateToListeningMode: () -> Unit,
    navigateToMyMusic: () -> Unit,
) {
    composable<MainScreenRoute>(typeMap = mainScreenTypeMap) { backStackEntry ->
        MainScreen(
            hintSecretPlaylistEntry = backStackEntry.toRoute<MainScreenRoute>().hintSecretPlaylistEntry,
            navigateToPlaylistDetail = navigateToPlaylistDetail,
            navigateToPlaylistEdit = navigateToPlaylistEdit,
            navigateToPlaylistAdd = navigateToPlaylistAdd,
            navigateToSetting = navigateToSetting,
            navigateToSecretPlaylist = navigateToSecretPlaylist,
            navigateToPlayerDetail = navigateToPlayerDetail,
            navigateToPlaylistDownload = navigateToPlaylistDownload,
            navigateToFileShareReceive = navigateToFileShareReceive,
            navigateToDataMigrationShare = navigateToDataMigrationShare,
            navigateToChordStudio = navigateToChordStudio,
            navigateToSeaCreature = navigateToSeaCreature,
            navigateToArcade = navigateToArcade,
            navigateToArcadeRun = navigateToArcadeRun,
            navigateToAbsolutePitch = navigateToAbsolutePitch,
            navigateToDailyTask = navigateToDailyTask,
            navigateToTraining = navigateToTraining,
            navigateToWrongAnswerNote = navigateToWrongAnswerNote,
            navigateToExamAndPractice = navigateToExamAndPractice,
            navigateToPlaylistTrack = navigateToPlaylistTrack,
            navigateToLyricsEdit = navigateToLyricsEdit,
            navigateToAudioEdit = navigateToAudioEdit,
            navigateToMelodyEdit = navigateToMelodyEdit,
            navigateToThumbnailEdit = navigateToThumbnailEdit,
            navigateToBackupRestore = navigateToBackupRestore,
            navigateToListeningMode = navigateToListeningMode,
            navigateToMyMusic = navigateToMyMusic,
        )
    }
}
