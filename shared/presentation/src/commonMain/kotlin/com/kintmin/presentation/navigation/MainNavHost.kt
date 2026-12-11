package com.kintmin.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.navOptions
import com.kintmin.presentation.deeplink.DeepLinkConstants
import com.kintmin.presentation.ui.audio_edit.navigation.audioEditScreen
import com.kintmin.presentation.ui.audio_edit.navigation.navigateToAudioEditScreen
import com.kintmin.presentation.ui.karaoke_pitch.navigation.karaokePitchScreen
import com.kintmin.presentation.ui.karaoke_pitch_edit.navigation.karaokePitchEditScreen
import com.kintmin.presentation.ui.karaoke_pitch_edit.navigation.navigateToKaraokePitchEditScreen
import com.kintmin.presentation.ui.karaoke_pitch.navigation.navigateToKaraokePitchScreen
import com.kintmin.presentation.ui.audio_media_detail.navigation.audioMediaDetailScreen
import com.kintmin.presentation.ui.audio_media_detail.navigation.navigateToAudioMediaDetailScreen
import com.kintmin.presentation.ui.audio_media_information_edit.navigation.audioMediaInformationEdit
import com.kintmin.presentation.ui.audio_media_information_edit.navigation.navigateToAudioMediaInformationEditScreen
import com.kintmin.presentation.ui.karaoke_search.navigation.karaokeSearchScreen
import com.kintmin.presentation.ui.karaoke_search.navigation.navigateToKaraokeSearchScreen
import com.kintmin.presentation.ui.lyrics_detail.navigation.lyricsDetailScreen
import com.kintmin.presentation.ui.lyrics_detail.navigation.navigateToLyricsDetailScreen
import com.kintmin.presentation.ui.lyrics_edit.navigation.lyricsEditScreen
import com.kintmin.presentation.ui.lyrics_edit.navigation.navigateToLyricsEditScreen
import com.kintmin.presentation.ui.lyrics_search.navigation.lyricsSearchScreen
import com.kintmin.presentation.ui.lyrics_search.navigation.navigateToLyricsSearchScreen
import com.kintmin.presentation.ui.lyrics_search.navigation.LyricsSearchScreenRoute
import com.kintmin.presentation.ui.lyrics_viewer.navigation.lyricsViewerScreen
import com.kintmin.presentation.ui.lyrics_viewer.navigation.navigateToLyricsViewerScreen
import com.kintmin.presentation.ui.main.MainTabItem
import com.kintmin.presentation.ui.main.navigation.MainScreenRoute
import com.kintmin.presentation.ui.main.navigation.mainScreen
import com.kintmin.presentation.ui.main.navigation.navigateToMainScreen
import com.kintmin.presentation.ui.listening_mode.navigation.listeningModeScreen
import com.kintmin.presentation.ui.listening_mode.navigation.navigateToListeningModeScreen
import com.kintmin.presentation.ui.player_detail.navigation.navigateToPlayerDetailScreen
import com.kintmin.presentation.ui.player_detail.navigation.playerDetailScreen
import com.kintmin.presentation.ui.playlist_add.navigation.navigateToPlaylistAddScreen
import com.kintmin.presentation.ui.playlist_add.navigation.playlistAdd
import com.kintmin.presentation.ui.playlist_detail.navigation.navigateToPlaylistDetailScreen
import com.kintmin.presentation.ui.playlist_detail.navigation.playlistDetail
import com.kintmin.presentation.ui.playlist_download.navigation.navigateToPlaylistDownloadScreen
import com.kintmin.presentation.ui.playlist_download.navigation.playlistDownloadScreen
import com.kintmin.presentation.ui.playlist_edit.navigation.navigateToPlaylistEditScreen
import com.kintmin.presentation.ui.playlist_edit.navigation.playlistEdit
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.presentation.ui.thumbnail_edit.navigation.navigateToThumbnailEditScreen
import com.kintmin.presentation.ui.thumbnail_edit.navigation.thumbnailEditScreen
import com.kintmin.presentation.ui.secret_playlist.navigation.navigateToSecretPlaylistScreen
import com.kintmin.presentation.ui.secret_playlist.navigation.secretPlaylistScreen
import com.kintmin.presentation.ui.setting.app_log.navigation.appLogScreen
import com.kintmin.presentation.ui.setting.app_log.navigation.navigateToAppLogScreen
import com.kintmin.presentation.ui.setting.backup_restore.navigation.navigateToSettingBackupRestoreScreen
import com.kintmin.presentation.ui.setting.backup_restore.navigation.SettingBackupRestoreScreenRoute
import com.kintmin.presentation.ui.setting.backup_restore.navigation.settingBackupRestoreScreen
import com.kintmin.presentation.ui.setting.backup_restore_preview.navigation.navigateToSettingBackupRestorePreviewScreen
import com.kintmin.presentation.ui.setting.backup_restore_preview.navigation.settingBackupRestorePreviewScreen
import com.kintmin.presentation.ui.setting.backup_restore_select.navigation.navigateToSettingBackupRestoreSelectScreen
import com.kintmin.presentation.ui.setting.backup_restore_select.navigation.settingBackupRestoreSelectScreen
import com.kintmin.presentation.ui.setting.data_migration_receive.navigation.navigateToSettingDataMigrationReceiveScreen
import com.kintmin.presentation.ui.setting.data_migration_receive.navigation.settingDataMigrationReceiveScreen
import com.kintmin.presentation.ui.setting.data_migration_send.navigation.navigateToSettingDataMigrationSendScreen
import com.kintmin.presentation.ui.setting.data_migration_send.navigation.settingDataMigrationSendScreen
import com.kintmin.presentation.ui.setting.data_migration_share.MigrationShareKind
import com.kintmin.presentation.ui.setting.data_migration_share.navigation.navigateToSettingDataMigrationShareScreen
import com.kintmin.presentation.ui.setting.data_migration_share.navigation.settingDataMigrationShareScreen
import com.kintmin.presentation.ui.setting.data_migration_share_audio.navigation.navigateToSettingDataMigrationShareAudioScreen
import com.kintmin.presentation.ui.setting.data_migration_share_audio.navigation.settingDataMigrationShareAudioScreen
import com.kintmin.presentation.ui.setting.data_migration_share_playlist.navigation.navigateToSettingDataMigrationSharePlaylistScreen
import com.kintmin.presentation.ui.setting.data_migration_share_playlist.navigation.settingDataMigrationSharePlaylistScreen
import com.kintmin.presentation.ui.setting.device_save.navigation.navigateToSettingDeviceSaveScreen
import com.kintmin.presentation.ui.setting.device_save.navigation.settingDeviceSaveScreen
import com.kintmin.presentation.ui.setting.device_save_select.navigation.navigateToSettingDeviceSaveSelectScreen
import com.kintmin.presentation.ui.setting.device_save_select.navigation.settingDeviceSaveSelectScreen
import com.kintmin.presentation.ui.setting.file_share_receive.navigation.navigateToSettingFileShareReceiveScreen
import com.kintmin.presentation.ui.setting.file_share_receive.navigation.settingFileShareReceiveScreen
import com.kintmin.presentation.ui.setting.navigation.navigateToSettingScreen
import com.kintmin.presentation.ui.setting.secret_playlist_guide.navigation.navigateToSettingSecretPlaylistGuideScreen
import com.kintmin.presentation.ui.setting.secret_playlist_guide.navigation.settingSecretPlaylistGuideScreen
import com.kintmin.presentation.ui.setting.navigation.settingGraph
import com.kintmin.presentation.ui.my_music_audio_list.navigation.myMusicAudioListScreen
import com.kintmin.presentation.ui.my_music_audio_list.navigation.navigateToMyMusicAudioListScreen
import com.kintmin.presentation.ui.step.navigation.navigateToStepScreen
import com.kintmin.presentation.ui.year_in_listening.navigation.navigateToYearInListeningScreen
import com.kintmin.presentation.ui.year_in_listening.navigation.yearInListeningScreen
import com.kintmin.presentation.ui.step.navigation.stepScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest

val navOptions = navOptions {
    launchSingleTop = true
    restoreState = true
}

private val ScreenSlideSpec = tween<IntOffset>(300)

@Composable
fun MainNavHost(
    navController: NavHostController,
    navigationEventFlow: Flow<NavigationEvent>,
    mustLeaveSecretScreens: StateFlow<Boolean>,
    onSecretScreensLeft: () -> Unit,
    onDeepLink: (url: String) -> Unit,
) {
    // 이 항목으로 가는 전환은 그리지 않는다. 다시 보인 뒤 비밀 화면이 밀려 나가는 모습이 보이면 안 된다.
    var instantEntryId by remember { mutableStateOf<String?>(null) }
    fun <T> AnimatedContentTransitionScope<NavBackStackEntry>.unlessInstant(none: T, transition: () -> T): T =
        if (targetState.id == instantEntryId) none else transition()

    NavHost(
        navController = navController,
        startDestination = MainScreenRoute(MainTabItem.Playlist),
        enterTransition = {
            unlessInstant(EnterTransition.None) {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = ScreenSlideSpec,
                )
            }
        },
        exitTransition = {
            unlessInstant(ExitTransition.None) {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = ScreenSlideSpec,
                )
            }
        },
        popEnterTransition = {
            unlessInstant(EnterTransition.None) {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = ScreenSlideSpec,
                )
            }
        },
        popExitTransition = {
            unlessInstant(ExitTransition.None) {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = ScreenSlideSpec,
                )
            }
        },
    ) {
        mainScreen(
            navigateToPlaylistDetail = { playlistId, isBasePlaylist ->
                navController.navigateToPlaylistDetailScreen(
                    playlistId = playlistId,
                    navOptions = navOptions,
                    isBasePlaylist = isBasePlaylist,
                )
            },
            navigateToPlaylistEdit = { playlistId ->
                navController.navigateToPlaylistEditScreen(playlistId, null, navOptions)
            },
            navigateToPlaylistAdd = { playlistId, playlistName ->
                navController.navigateToPlaylistAddScreen(playlistId, navOptions, playlistName)
            },
            navigateToSetting = {
                navController.navigateToSettingScreen(navOptions)
            },
            navigateToSecretPlaylist = {
                navController.navigateToSecretPlaylistScreen(navOptions)
            },
            navigateToPlayerDetail = {
                navController.navigateToPlayerDetailScreen(navOptions)
            },
            navigateToPlaylistDownload = { url ->
                navController.navigateToPlaylistDownloadScreen(url, navOptions)
            },
            navigateToFileShareReceive = {
                navController.navigateToSettingFileShareReceiveScreen(navOptions)
            },
            navigateToDataMigrationReceive = {
                navController.navigateToSettingDataMigrationReceiveScreen(navOptions)
            },
            navigateToDataMigrationSend = {
                navController.navigateToSettingDataMigrationShareScreen(navOptions)
            },
            navigateToDeviceSave = {
                navController.navigateToSettingDeviceSaveScreen(navOptions)
            },
            navigateToPlaylistTrack = { playlistId, audioMediaId, isBasePlaylist ->
                navController.navigateToPlaylistDetailScreen(
                    playlistId = playlistId,
                    focusAudioMediaId = audioMediaId,
                    navOptions = navOptions,
                    isBasePlaylist = isBasePlaylist,
                )
            },
            navigateToLyricsEdit = { audioMediaId ->
                navController.navigateToLyricsEditScreen(audioMediaId, navOptions)
            },
            navigateToAudioEdit = { audioMediaId ->
                navController.navigateToAudioEditScreen(audioMediaId, navOptions)
            },
            navigateToBackupRestore = {
                navController.navigateToSettingBackupRestoreScreen(navOptions)
            },
            navigateToListeningMode = {
                navController.navigateToListeningModeScreen(navOptions)
            },
            navigateToMyMusicAudioList = { kind ->
                navController.navigateToMyMusicAudioListScreen(kind, navOptions)
            },
            navigateToYearInListening = {
                navController.navigateToYearInListeningScreen(navOptions)
            },
        )

        myMusicAudioListScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToAudioMediaDetail = { audioMediaId ->
                navController.navigateToAudioMediaDetailScreen(audioMediaId, navOptions)
            },
        )

        yearInListeningScreen(
            navigateToBack = { navController.popBackStack() },
        )
        playlistDownloadScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToPlaylist = { playlistId ->
                navController.popBackStack()
                navController.navigateToPlaylistDetailScreen(playlistId = playlistId, navOptions = navOptions)
            },
        )
        secretPlaylistScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToPlaylistDetail = { playlistId ->
                navController.navigateToPlaylistDetailScreen(
                    playlistId = playlistId,
                    navOptions = navOptions,
                    isBasePlaylist = false,
                )
            },
            navigateToPlaylistEdit = { playlistId ->
                navController.navigateToPlaylistEditScreen(playlistId, null, navOptions)
            },
            navigateToPlaylistAdd = { playlistId, playlistName ->
                navController.navigateToPlaylistAddScreen(playlistId, navOptions, playlistName)
            },
            navigateToPlayerDetail = {
                navController.navigateToPlayerDetailScreen(navOptions)
            },
            navigateToListeningMode = {
                navController.navigateToListeningModeScreen(navOptions)
            },
        )
        playlistDetail(
            navigateToBack = { navController.popBackStack() },
            navigateToAddAudioMediaScreen = { playlistId, playlistName ->
                navController.navigateToPlaylistAddScreen(playlistId, navOptions, playlistName)
            },
            navigateToPlaylistEditScreen = { playlistId, focusAudioMediaId ->
                navController.navigateToPlaylistEditScreen(playlistId, focusAudioMediaId, navOptions)
            },
            navigateToAudioDetailScreen = { audioMediaId ->
                navController.navigateToAudioMediaDetailScreen(audioMediaId, navOptions)
            },
            navigateToAudioEditScreen = { audioMediaId ->
                navController.navigateToAudioMediaInformationEditScreen(audioMediaId, navOptions)
            },
            navigateToPlayerDetail = {
                navController.navigateToPlayerDetailScreen(navOptions)
            },
            navigateToListeningMode = {
                navController.navigateToListeningModeScreen(navOptions)
            },
        )
        playlistEdit(
            navigateToBack = { navController.popBackStack() },
            navigateToThumbnailEdit = { playlistId ->
                navController.navigateToThumbnailEditScreen(
                    target = ThumbnailEditTarget.Playlist,
                    targetId = playlistId,
                    navOptions = navOptions,
                )
            },
        )
        playlistAdd(
            navigateToBack = { navController.popBackStack() }
        )
        audioMediaDetailScreen(
            navigateToBack = { navController.popBackStack() },
            navigationToAudioMediaInformationEditScreen = { audioMediaId ->
                navController.navigateToAudioMediaInformationEditScreen(audioMediaId, navOptions)
            },
            navigateToMainSearchTab = { url ->
                navController.navigateToMainScreen(
                    MainTabItem.Search,
                    navOptions,
                    url,
                )
            },
            navigateToPlaylistDetailScreen = { playlistId, audioMediaId ->
                onDeepLink(DeepLinkConstants.UrlBuilder.playlistContentScreen(playlistId, audioMediaId))
            },
            navigateToLyricsSearch = { audioMediaId, query, durationSeconds, playbackDurationSeconds ->
                navController.navigateToLyricsSearchScreen(
                    audioMediaId,
                    query,
                    durationSeconds,
                    navOptions,
                    playbackDurationSeconds,
                )
            },
            navigateToLyricsViewer = { audioMediaId ->
                navController.navigateToLyricsViewerScreen(audioMediaId, navOptions)
            },
            navigateToKaraokeSearch = { audioMediaId, query ->
                navController.navigateToKaraokeSearchScreen(audioMediaId, query, navOptions)
            },
            navigateToAudioEdit = { audioMediaId ->
                navController.navigateToAudioEditScreen(audioMediaId, navOptions)
            },
            navigateToDeviceSave = { audioMediaId ->
                navController.navigateToSettingDeviceSaveScreen(navOptions, preselectedMediaId = audioMediaId)
            },
            navigateToKaraokePitch = { audioMediaId ->
                navController.navigateToKaraokePitchScreen(audioMediaId, navOptions)
            },
        )
        audioMediaInformationEdit(
            navigateToBack = { navController.popBackStack() },
            navigateToThumbnailEdit = { audioMediaId ->
                navController.navigateToThumbnailEditScreen(
                    target = ThumbnailEditTarget.AudioMedia,
                    targetId = audioMediaId,
                    navOptions = navOptions,
                )
            },
        )
        thumbnailEditScreen(
            navigateToBack = { navController.popBackStack() },
        )
        audioEditScreen(
            navigateToBack = { navController.popBackStack() },
        )
        karaokePitchScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToNoteEdit = { route ->
                navController.navigateToKaraokePitchEditScreen(route, navOptions)
            },
        )
        karaokePitchEditScreen(
            navigateToBack = { navController.popBackStack() },
        )
        lyricsSearchScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToLyricsEdit = { audioMediaId ->
                navController.navigateToLyricsEditScreen(audioMediaId, navOptions)
            },
            navigateToLyricsDetail = { audioMediaId, trackName, artistName, plainLyrics, syncedLyrics ->
                navController.navigateToLyricsDetailScreen(
                    audioMediaId = audioMediaId,
                    trackName = trackName,
                    artistName = artistName,
                    plainLyrics = plainLyrics,
                    syncedLyrics = syncedLyrics,
                    navOptions = navOptions,
                )
            },
        )
        lyricsDetailScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToLyricsViewer = { audioMediaId ->
                navController.popBackStack<LyricsSearchScreenRoute>(inclusive = true)
                navController.navigateToLyricsViewerScreen(audioMediaId, navOptions)
            },
        )
        karaokeSearchScreen(
            navigateToBack = { navController.popBackStack() },
        )

        settingGraph(
            navigateToBack = { navController.popBackStack() },
            navigateToStep = {
                navController.navigateToStepScreen(navOptions)
            },
            navigateToAppLog = {
                navController.navigateToAppLogScreen(navOptions)
            },
            navigateToSecretPlaylistGuide = {
                navController.navigateToSettingSecretPlaylistGuideScreen(navOptions)
            },
            navigateToBackupRestore = {
                navController.navigateToSettingBackupRestoreScreen(navOptions)
            },
        ) {
            appLogScreen(
                navigateToBack = { navController.popBackStack() },
            )

            stepScreen(
                navigateToBack = { navController.popBackStack() },
            )

            settingFileShareReceiveScreen(
                navigateToBack = { navController.popBackStack() },
            )

            settingDataMigrationShareScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToSync = {
                    navController.navigateToSettingDataMigrationSendScreen(MigrationShareKind.SYNC, navOptions)
                },
                navigateToPlaylistSelect = {
                    navController.navigateToSettingDataMigrationSharePlaylistScreen(navOptions)
                },
                navigateToAudioMediaSelect = {
                    navController.navigateToSettingDataMigrationShareAudioScreen(navOptions)
                },
            )

            settingDataMigrationSharePlaylistScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToSend = { playlistIdList ->
                    navController.navigateToSettingDataMigrationSendScreen(
                        kind = MigrationShareKind.PLAYLIST,
                        navOptions = navOptions,
                        idList = playlistIdList,
                    )
                },
            )

            settingDataMigrationShareAudioScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToSend = { audioMediaIdList ->
                    navController.navigateToSettingDataMigrationSendScreen(
                        kind = MigrationShareKind.AUDIO_MEDIA,
                        navOptions = navOptions,
                        idList = audioMediaIdList,
                    )
                },
            )

            settingDataMigrationSendScreen(
                navigateToBack = { navController.popBackStack() },
            )

            settingDataMigrationReceiveScreen(
                navigateToBack = { navController.popBackStack() },
            )

            settingBackupRestoreScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToRestoreSelect = {
                    navController.navigateToSettingBackupRestoreSelectScreen(navOptions)
                },
                navigateToRestorePreview = { fileName ->
                    navController.navigateToSettingBackupRestorePreviewScreen(fileName, navOptions)
                },
                navigateToDataMigrationSync = {
                    onDeepLink(DeepLinkConstants.UrlBuilder.dataMigrationSyncScreen())
                },
            )

            settingBackupRestoreSelectScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToRestorePreview = { fileName ->
                    navController.navigateToSettingBackupRestorePreviewScreen(fileName, navOptions)
                },
            )

            settingBackupRestorePreviewScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToBackupRestore = {
                    navController.popBackStack(SettingBackupRestoreScreenRoute, inclusive = false)
                },
            )

            settingDeviceSaveScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToDeviceSaveSelect = { preselectedMediaId ->
                    navController.navigateToSettingDeviceSaveSelectScreen(navOptions, preselectedMediaId)
                },
            )

            settingSecretPlaylistGuideScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToTryEntry = {
                    onDeepLink(DeepLinkConstants.UrlBuilder.secretPlaylistEntryHint())
                },
            )

            settingDeviceSaveSelectScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToAudioEdit = { audioMediaId ->
                    navController.navigateToAudioEditScreen(audioMediaId, navOptions)
                },
            )
        }

        playerDetailScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToAudioMediaDetail = { audioMediaId ->
                navController.navigateToAudioMediaDetailScreen(audioMediaId, navOptions)
            },
            navigateToAudioMediaInformationEdit = { audioMediaId ->
                navController.navigateToAudioMediaInformationEditScreen(audioMediaId, navOptions)
            },
            navigateToPlayingPlaylist = { playlistId, audioMediaId ->
                onDeepLink(DeepLinkConstants.UrlBuilder.playlistContentScreen(playlistId, audioMediaId))
            },
            navigateToLyricsSearch = { audioMediaId, query, durationSeconds, playbackDurationSeconds ->
                navController.navigateToLyricsSearchScreen(
                    audioMediaId,
                    query,
                    durationSeconds,
                    navOptions,
                    playbackDurationSeconds,
                )
            },
            navigateToLyricsViewer = { audioMediaId ->
                navController.navigateToLyricsViewerScreen(audioMediaId, navOptions)
            },
            navigateToListeningMode = {
                navController.navigateToListeningModeScreen(navOptions)
            },
        )
        listeningModeScreen(
            navigateToBack = { navController.popBackStack() },
        )
        lyricsViewerScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToLyricsEdit = { audioMediaId ->
                navController.navigateToLyricsEditScreen(audioMediaId, navOptions)
            },
            navigateToPlayerDetail = {
                navController.navigateToPlayerDetailScreen(navOptions)
            },
        )
        lyricsEditScreen(
            navigateToBack = { navController.popBackStack() },
        )
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnSecretScreensLeft by rememberUpdatedState(onSecretScreensLeft)
    LaunchedEffect(navController, mustLeaveSecretScreens, lifecycle) {
        secretScreensLeaveRequests(mustLeaveSecretScreens, lifecycle.currentStateFlow).collect {
            instantEntryId = navController.leaveSecretScreens()
            currentOnSecretScreensLeft()
        }
    }
    LaunchedEffect(navController) {
        // 걷은 뒤 다음 이동부터는 전환을 그린다. 메인은 스택 뿌리에 남아 되돌아올 때도 같은 항목이다.
        navController.currentBackStackEntryFlow.collect { if (it.id != instantEntryId) instantEntryId = null }
    }

    LaunchedEffect(navController, navigationEventFlow) {
        navigationEventFlow.collectLatest { navigationEvent ->
            consumeNavigationEvent(navController, navigationEvent)
        }
    }
}

private fun consumeNavigationEvent(
    navController: NavHostController,
    navigationEvent: NavigationEvent,
) {
    when (navigationEvent) {
        NavigationEvent.PopAll -> {
            navController.navigateToMainOnly()
        }
        NavigationEvent.NavigateToSettings -> {
            navController.navigateToSettingScreen(navOptions)
        }
        NavigationEvent.NavigateToSettingAppLog -> {
            navController.navigateToAppLogScreen(navOptions)
        }
        NavigationEvent.NavigateToSettingDataMigrationShare -> {
            navController.navigateToSettingDataMigrationShareScreen(navOptions)
        }
        NavigationEvent.NavigateToSettingDataMigrationSync -> {
            navController.navigateToSettingDataMigrationSendScreen(MigrationShareKind.SYNC, navOptions)
        }
        NavigationEvent.NavigateToStep -> {
            navController.navigateToStepScreen(navOptions)
        }
        is NavigationEvent.NavigateToMainDownloadTab -> {
            navController.navigateToMainScreen(
                MainTabItem.Search,
                navOptions,
                navigationEvent.targetUrl,
            )
        }
        NavigationEvent.HintSecretPlaylistEntry -> {
            // 새 항목이라야 인자를 읽는다. 같은 자리를 다시 쓰면 이전 인자가 남는다.
            navController.navigate(MainScreenRoute(MainTabItem.Playlist, hintSecretPlaylistEntry = true)) {
                popUpTo(navController.graph.startDestinationId) {
                    inclusive = true
                }
            }
        }
        NavigationEvent.NavigateToMainPlaylistsTab -> {
            navController.navigateToMainScreen(
                MainTabItem.Playlist,
                navOptions,
            )
        }
        is NavigationEvent.NavigateToPlaylistContent -> {
            navController.navigateToPlaylistDetailScreen(
                navigationEvent.playlistId,
                navigationEvent.focusAudioMediaId,
                navOptions,
            )
        }
        is NavigationEvent.NavigateToPlaylistAdd -> {
            navController.navigateToPlaylistAddScreen(
                navigationEvent.playlistId,
                navOptions,
            )
        }
        is NavigationEvent.NavigateToAudioMedia -> {
            navController.navigateToAudioMediaDetailScreen(
                navigationEvent.audioMediaId,
                navOptions,
            )
        }
        is NavigationEvent.NavigateToLyricsViewer -> {
            navController.navigateToLyricsViewerScreen(
                navigationEvent.audioMediaId,
                navOptions,
            )
        }
        NavigationEvent.NavigateToPlayer -> {
            navController.navigateToPlayerDetailScreen(navOptions)
        }
    }
}

/**
 * 메인까지 걷어 내고 새로 띄운 메인 항목의 id 를 돌려준다. 메인 하나뿐이면 null —
 * 앱이 뜰 때마다 메인을 다시 만들지 않게 한다.
 *
 * 스택 전체를 보는 API 가 공개돼 있지 않아 가려진 비밀 화면을 골라낼 수 없다. 통째로 비운다.
 */
private fun NavHostController.leaveSecretScreens(): String? {
    if (previousBackStackEntry == null) return null
    navigateToMainOnly()
    return currentBackStackEntry?.id
}

private fun NavHostController.navigateToMainOnly() {
    navigate(MainScreenRoute(MainTabItem.Playlist)) {
        popUpTo(graph.startDestinationId) {
            inclusive = true
        }
        launchSingleTop = true
    }
}

