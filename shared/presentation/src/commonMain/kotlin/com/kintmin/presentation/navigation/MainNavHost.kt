package com.kintmin.presentation.navigation

import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.edition.rule.EditionFeatures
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
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.NavOptions
import androidx.navigation.compose.NavHost
import androidx.navigation.navOptions
import com.kintmin.presentation.deeplink.DeepLinkConstants
import com.kintmin.presentation.ui.audio_edit.navigation.audioEditScreen
import com.kintmin.presentation.ui.audio_edit.navigation.navigateToAudioEditScreen
import com.kintmin.presentation.ui.ear_training.lesson.navigation.LessonScreenRoute
import com.kintmin.presentation.ui.ear_training.lesson.navigation.lessonScreen
import com.kintmin.presentation.ui.ear_training.lesson.navigation.navigateToLessonScreen
import com.kintmin.presentation.ui.ear_training.training.navigation.navigateToTrainingScreen
import com.kintmin.presentation.ui.ear_training.training.navigation.trainingScreen
import com.kintmin.presentation.ui.ear_training.training_run.navigation.TrainingRunScreenRoute
import com.kintmin.presentation.ui.ear_training.training_run.navigation.navigateToTrainingRunScreen
import com.kintmin.presentation.ui.ear_training.training_run.navigation.trainingRunScreen
import com.kintmin.presentation.ui.ear_training.wrong_answer_note.navigation.navigateToWrongAnswerNoteScreen
import com.kintmin.presentation.ui.ear_training.wrong_answer_note.navigation.wrongAnswerNoteScreen
import com.kintmin.presentation.ui.karaoke_pitch.navigation.karaokePitchScreen
import com.kintmin.presentation.ui.chord_studio.navigation.ChordStudioScreenRoute
import com.kintmin.presentation.ui.chord_studio.navigation.chordStudioScreen
import com.kintmin.presentation.ui.chord_studio.navigation.navigateToChordStudioScreen
import com.kintmin.presentation.ui.ear_training.absolute_pitch.navigation.absolutePitchScreen
import com.kintmin.presentation.ui.ear_training.absolute_pitch.navigation.navigateToAbsolutePitchScreen
import com.kintmin.presentation.ui.ear_training.arcade.navigation.arcadeScreen
import com.kintmin.presentation.ui.ear_training.arcade.navigation.navigateToArcadeScreen
import com.kintmin.presentation.ui.ear_training.arcade_run.navigation.arcadeRunScreen
import com.kintmin.presentation.ui.ear_training.arcade_run.navigation.navigateToArcadeRunScreen
import com.kintmin.presentation.ui.ear_training.bass_line_test.navigation.bassLineTestScreen
import com.kintmin.presentation.ui.ear_training.bass_line_test.navigation.navigateToBassLineTestScreen
import com.kintmin.presentation.ui.ear_training.cadence_test.navigation.cadenceTestScreen
import com.kintmin.presentation.ui.ear_training.cadence_test.navigation.navigateToCadenceTestScreen
import com.kintmin.presentation.ui.ear_training.choice_exam_run.navigation.choiceExamRunScreen
import com.kintmin.presentation.ui.ear_training.choice_exam_run.navigation.navigateToChoiceExamRunScreen
import com.kintmin.presentation.ui.ear_training.chord_kind_test.navigation.chordKindTestScreen
import com.kintmin.presentation.ui.ear_training.chord_kind_test.navigation.navigateToChordKindTestScreen
import com.kintmin.presentation.ui.ear_training.custom_practice_edit.navigation.customPracticeEditScreen
import com.kintmin.presentation.ui.ear_training.custom_practice_edit.navigation.navigateToCustomPracticeEditScreen
import com.kintmin.presentation.ui.ear_training.custom_practice_run.navigation.customPracticeRunScreen
import com.kintmin.presentation.ui.ear_training.custom_practice_run.navigation.navigateToCustomPracticeRunScreen
import com.kintmin.presentation.ui.ear_training.ear_statistics.navigation.earStatisticsScreen
import com.kintmin.presentation.ui.ear_training.ear_statistics.navigation.navigateToEarStatisticsScreen
import com.kintmin.presentation.ui.ear_training.interval_test.navigation.intervalTestScreen
import com.kintmin.presentation.ui.ear_training.interval_test.navigation.navigateToIntervalTestScreen
import com.kintmin.presentation.ui.ear_training.melody_chord_test.navigation.melodyChordTestScreen
import com.kintmin.presentation.ui.ear_training.melody_chord_test.navigation.navigateToMelodyChordTestScreen
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.navigation.melodyDictationTestScreen
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.navigation.navigateToMelodyDictationTestScreen
import com.kintmin.presentation.ui.ear_training.melody_variation_test.navigation.melodyVariationTestScreen
import com.kintmin.presentation.ui.ear_training.melody_variation_test.navigation.navigateToMelodyVariationTestScreen
import com.kintmin.presentation.ui.ear_training.meter_test.navigation.meterTestScreen
import com.kintmin.presentation.ui.ear_training.meter_test.navigation.navigateToMeterTestScreen
import com.kintmin.presentation.ui.ear_training.navigation.earTrainingScreen
import com.kintmin.presentation.ui.ear_training.navigation.navigateToEarTrainingScreen
import com.kintmin.presentation.ui.ear_training.pitch_test.navigation.navigateToPitchTestScreen
import com.kintmin.presentation.ui.ear_training.pitch_test.navigation.pitchTestScreen
import com.kintmin.presentation.ui.ear_training.practice_room.navigation.navigateToPracticeRoomScreen
import com.kintmin.presentation.ui.ear_training.practice_room.navigation.practiceRoomScreen
import com.kintmin.presentation.ui.ear_training.progression_test.navigation.navigateToProgressionTestScreen
import com.kintmin.presentation.ui.ear_training.progression_test.navigation.progressionTestScreen
import com.kintmin.presentation.ui.ear_training.rhythm_test.navigation.navigateToRhythmTestScreen
import com.kintmin.presentation.ui.ear_training.rhythm_test.navigation.rhythmTestScreen
import com.kintmin.presentation.ui.ear_training.sea_creature.navigation.navigateToSeaCreatureScreen
import com.kintmin.presentation.ui.ear_training.sea_creature.navigation.seaCreatureScreen
import com.kintmin.presentation.ui.melody_edit.navigation.melodyEditScreen
import com.kintmin.presentation.ui.melody_edit.navigation.navigateToMelodyEditScreen
import com.kintmin.presentation.ui.karaoke_pitch_edit.navigation.karaokePitchEditScreen
import com.kintmin.presentation.ui.karaoke_pitch_edit.navigation.navigateToKaraokePitchEditScreen
import com.kintmin.presentation.ui.karaoke_pitch.navigation.navigateToKaraokePitchScreen
import com.kintmin.presentation.ui.audio_media_detail.navigation.AudioMediaDetailScreenRoute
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
import com.kintmin.presentation.ui.data_migration_receive.navigation.navigateToDataMigrationReceiveScreen
import com.kintmin.presentation.ui.data_migration_receive.navigation.dataMigrationReceiveScreen
import com.kintmin.presentation.ui.data_migration_send.navigation.navigateToDataMigrationSendScreen
import com.kintmin.presentation.ui.data_migration_send.navigation.dataMigrationSendScreen
import com.kintmin.presentation.ui.data_migration_share.MigrationShareKind
import com.kintmin.presentation.ui.data_migration_share.navigation.navigateToDataMigrationShareScreen
import com.kintmin.presentation.ui.data_migration_share.navigation.dataMigrationShareScreen
import com.kintmin.presentation.ui.data_migration_share_audio.navigation.navigateToDataMigrationShareAudioScreen
import com.kintmin.presentation.ui.data_migration_share_audio.navigation.dataMigrationShareAudioScreen
import com.kintmin.presentation.ui.data_migration_share_melody_project.navigation.dataMigrationShareMelodyProjectScreen
import com.kintmin.presentation.ui.data_migration_share_melody_project.navigation.navigateToDataMigrationShareMelodyProjectScreen
import com.kintmin.presentation.ui.data_migration_share_playlist.navigation.navigateToDataMigrationSharePlaylistScreen
import com.kintmin.presentation.ui.data_migration_share_playlist.navigation.dataMigrationSharePlaylistScreen
import com.kintmin.presentation.ui.device_save.navigation.navigateToDeviceSaveScreen
import com.kintmin.presentation.ui.device_save.navigation.deviceSaveScreen
import com.kintmin.presentation.ui.device_save_select.navigation.navigateToDeviceSaveSelectScreen
import com.kintmin.presentation.ui.device_save_select.navigation.deviceSaveSelectScreen
import com.kintmin.presentation.ui.file_share_receive.navigation.navigateToFileShareReceiveScreen
import com.kintmin.presentation.ui.file_share_receive.navigation.fileShareReceiveScreen
import com.kintmin.presentation.ui.setting.navigation.navigateToSettingScreen
import com.kintmin.presentation.ui.setting.oss_licenses.navigation.navigateToSettingOssLicensesScreen
import com.kintmin.presentation.ui.setting.oss_licenses.navigation.settingOssLicensesScreen
import com.kintmin.presentation.ui.setting.secret_playlist_guide.navigation.navigateToSettingSecretPlaylistGuideScreen
import com.kintmin.presentation.ui.setting.secret_playlist_guide.navigation.settingSecretPlaylistGuideScreen
import com.kintmin.presentation.ui.setting.navigation.settingGraph
import com.kintmin.presentation.ui.my_music.navigation.myMusicScreen
import com.kintmin.presentation.ui.my_music.navigation.navigateToMyMusicScreen
import com.kintmin.presentation.ui.my_music_audio_list.navigation.myMusicAudioListScreen
import com.kintmin.presentation.ui.my_music_audio_list.navigation.navigateToMyMusicAudioListScreen
import com.kintmin.presentation.ui.step.navigation.navigateToStepScreen
import com.kintmin.presentation.ui.year_in_listening.navigation.navigateToYearInListeningScreen
import com.kintmin.presentation.ui.year_in_listening.navigation.yearInListeningScreen
import com.kintmin.presentation.ui.step.navigation.stepScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest

private val singleTopRestoring = navOptions {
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
                    navOptions = singleTopRestoring,
                    isBasePlaylist = isBasePlaylist,
                )
            },
            navigateToPlaylistEdit = { playlistId ->
                navController.navigateToPlaylistEditScreen(playlistId, null, singleTopRestoring)
            },
            navigateToPlaylistAdd = { playlistId, playlistName ->
                navController.navigateToPlaylistAddScreen(playlistId, singleTopRestoring, playlistName)
            },
            navigateToSetting = {
                navController.navigateToSettingScreen(singleTopRestoring)
            },
            navigateToSecretPlaylist = {
                navController.navigateToSecretPlaylistScreen(singleTopRestoring)
            },
            navigateToPlayerDetail = {
                navController.navigateToPlayerDetailScreen(singleTopRestoring)
            },
            navigateToPlaylistDownload = { url ->
                navController.navigateToPlaylistDownloadScreen(url, singleTopRestoring)
            },
            navigateToFileShareReceive = {
                navController.navigateToFileShareReceiveScreen(singleTopRestoring)
            },
            navigateToDataMigrationShare = {
                navController.navigateToDataMigrationShareScreen(singleTopRestoring)
            },
            navigateToChordStudio = { startsFromTheme ->
                navController.navigateToChordStudioScreen(startsFromTheme, singleTopRestoring)
            },
            navigateToSeaCreature = { growth ->
                navController.navigateToSeaCreatureScreen(singleTopRestoring, growth)
            },
            navigateToArcade = {
                navController.navigateToArcadeScreen(singleTopRestoring)
            },
            navigateToArcadeRun = {
                navController.navigateToArcadeRunScreen(game = null, singleTopRestoring)
            },
            navigateToTraining = {
                navController.navigateToTrainingScreen(singleTopRestoring)
            },
            navigateToAbsolutePitch = {
                navController.navigateToAbsolutePitchScreen(singleTopRestoring)
            },
            navigateToEarTraining = {
                navController.navigateToEarTrainingScreen(singleTopRestoring)
            },
            navigateToPlaylistTrack = { playlistId, audioMediaId, isBasePlaylist ->
                navController.navigateToPlaylistDetailScreen(
                    playlistId = playlistId,
                    focusAudioMediaId = audioMediaId,
                    navOptions = singleTopRestoring,
                    isBasePlaylist = isBasePlaylist,
                )
            },
            navigateToLyricsEdit = { audioMediaId ->
                navController.navigateToLyricsEditScreen(audioMediaId, singleTopRestoring)
            },
            navigateToAudioEdit = { audioMediaId ->
                navController.navigateToAudioEditScreen(audioMediaId, singleTopRestoring)
            },
            navigateToMelodyEdit = { projectId ->
                navController.navigateToMelodyEditScreen(projectId, singleTopRestoring)
            },
            navigateToThumbnailEdit = { audioMediaId ->
                navController.navigateToThumbnailEditScreen(
                    target = ThumbnailEditTarget.AudioMedia,
                    targetId = audioMediaId,
                    navOptions = singleTopRestoring,
                )
            },
            navigateToBackupRestore = {
                navController.navigateToSettingBackupRestoreScreen(singleTopRestoring)
            },
            navigateToListeningMode = {
                navController.navigateToListeningModeScreen(singleTopRestoring)
            },
            navigateToMyMusic = {
                navController.navigateToMyMusicScreen(singleTopRestoring)
            },
        )

        myMusicScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToAudioMediaList = { kind ->
                navController.navigateToMyMusicAudioListScreen(kind, singleTopRestoring)
            },
            navigateToYearInListening = {
                navController.navigateToYearInListeningScreen(singleTopRestoring)
            },
        )

        myMusicAudioListScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToAudioMediaDetail = { audioMediaId ->
                navController.navigateToAudioMediaDetailScreen(audioMediaId, singleTopRestoring)
            },
        )

        yearInListeningScreen(
            navigateToBack = { navController.popBackStack() },
        )
        // 덜어낸 화면은 등록도 상수 분기에 넣어야 R8 가 화면과 ViewModel 까지 지운다.
        if (EditionFeatures.YOUTUBE) {
            playlistDownloadScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToPlaylist = { playlistId ->
                    navController.popBackStack()
                    navController.navigateToPlaylistDetailScreen(playlistId = playlistId, navOptions = singleTopRestoring)
                },
            )
        }
        secretPlaylistScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToPlaylistDetail = { playlistId ->
                navController.navigateToPlaylistDetailScreen(
                    playlistId = playlistId,
                    navOptions = singleTopRestoring,
                    isBasePlaylist = false,
                )
            },
            navigateToPlaylistEdit = { playlistId ->
                navController.navigateToPlaylistEditScreen(playlistId, null, singleTopRestoring)
            },
            navigateToPlaylistAdd = { playlistId, playlistName ->
                navController.navigateToPlaylistAddScreen(playlistId, singleTopRestoring, playlistName)
            },
            navigateToPlayerDetail = {
                navController.navigateToPlayerDetailScreen(singleTopRestoring)
            },
            navigateToListeningMode = {
                navController.navigateToListeningModeScreen(singleTopRestoring)
            },
        )
        playlistDetail(
            navigateToBack = { navController.popBackStack() },
            navigateToAddAudioMediaScreen = { playlistId, playlistName ->
                navController.navigateToPlaylistAddScreen(playlistId, singleTopRestoring, playlistName)
            },
            navigateToPlaylistEditScreen = { playlistId, focusAudioMediaId ->
                navController.navigateToPlaylistEditScreen(playlistId, focusAudioMediaId, singleTopRestoring)
            },
            navigateToAudioDetailScreen = { audioMediaId ->
                navController.navigateToAudioMediaDetailScreen(audioMediaId, singleTopRestoring)
            },
            navigateToAudioEditScreen = { audioMediaId ->
                navController.navigateToAudioMediaInformationEditScreen(audioMediaId, singleTopRestoring)
            },
            navigateToPlayerDetail = {
                navController.navigateToPlayerDetailScreen(singleTopRestoring)
            },
            navigateToListeningMode = {
                navController.navigateToListeningModeScreen(singleTopRestoring)
            },
        )
        playlistEdit(
            navigateToBack = { navController.popBackStack() },
            navigateToThumbnailEdit = { playlistId ->
                navController.navigateToThumbnailEditScreen(
                    target = ThumbnailEditTarget.Playlist,
                    targetId = playlistId,
                    navOptions = singleTopRestoring,
                )
            },
        )
        playlistAdd(
            navigateToBack = { navController.popBackStack() }
        )
        audioMediaDetailScreen(
            navigateToBack = { navController.popBackStack() },
            navigationToAudioMediaInformationEditScreen = { audioMediaId ->
                navController.navigateToAudioMediaInformationEditScreen(audioMediaId, singleTopRestoring)
            },
            navigateToMainSearchTab = { url ->
                navController.navigateToMainScreen(
                    MainTabItem.Search,
                    singleTopRestoring,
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
                    singleTopRestoring,
                    playbackDurationSeconds,
                )
            },
            navigateToLyricsViewer = { audioMediaId ->
                navController.navigateToLyricsViewerScreen(audioMediaId, singleTopRestoring)
            },
            navigateToKaraokeSearch = { audioMediaId, query ->
                navController.navigateToKaraokeSearchScreen(audioMediaId, query, singleTopRestoring)
            },
            navigateToAudioEdit = { audioMediaId ->
                navController.navigateToAudioEditScreen(audioMediaId, singleTopRestoring)
            },
            navigateToMelodyEdit = { projectId ->
                navController.navigateToMelodyEditScreen(projectId, singleTopRestoring)
            },
            navigateToDeviceSave = { audioMediaId ->
                navController.navigateToDeviceSaveScreen(audioMediaId, singleTopRestoring)
            },
            navigateToKaraokePitch = { audioMediaId ->
                navController.navigateToKaraokePitchScreen(audioMediaId, singleTopRestoring)
            },
        )
        audioMediaInformationEdit(
            navigateToBack = { navController.popBackStack() },
            navigateAfterDelete = {
                // 상세에서 열었으면 그 상세도 지운 곡을 가리키므로 함께 닫는다.
                val isOpenedFromDetail = navController.previousBackStackEntry
                    ?.destination?.hasRoute<AudioMediaDetailScreenRoute>() == true
                if (isOpenedFromDetail) {
                    navController.popBackStack<AudioMediaDetailScreenRoute>(inclusive = true)
                } else {
                    navController.popBackStack()
                }
            },
            navigateToThumbnailEdit = { audioMediaId ->
                navController.navigateToThumbnailEditScreen(
                    target = ThumbnailEditTarget.AudioMedia,
                    targetId = audioMediaId,
                    navOptions = singleTopRestoring,
                )
            },
        )
        thumbnailEditScreen(
            navigateToBack = { navController.popBackStack() },
        )
        audioEditScreen(
            navigateToBack = { navController.popBackStack() },
        )
        melodyEditScreen(
            navigateToBack = { navController.popBackStack() },
        )
        chordStudioScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToMelodyEdit = { projectId ->
                // 만든 것은 프로젝트에 담겼다. 거기서 뒤로 가면 저장하기 전의 화면이 아니라 들어온 곳이 보여야 한다.
                navController.navigateToMelodyEditScreen(
                    projectId,
                    navOptions {
                        popUpTo<ChordStudioScreenRoute> { inclusive = true }
                        launchSingleTop = true
                    },
                )
            },
        )
        seaCreatureScreen(
            navigateToBack = { navController.popBackStack() },
        )
        arcadeScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToRun = { game ->
                navController.navigateToArcadeRunScreen(game, singleTopRestoring)
            },
        )
        arcadeRunScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToLesson = { lesson ->
                navController.navigateToLessonScreen(lesson, isDaily = false, singleTopRestoring)
            },
        )
        trainingScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToDailyTask = { task ->
                navController.navigateToDailyTask(task, singleTopRestoring)
            },
            navigateToWrongAnswerNote = {
                navController.navigateToWrongAnswerNoteScreen(singleTopRestoring)
            },
            navigateToPracticeRoom = {
                navController.navigateToPracticeRoomScreen(singleTopRestoring)
            },
            navigateToLesson = { lesson ->
                navController.navigateToLessonScreen(lesson, isDaily = false, singleTopRestoring)
            },
        )
        lessonScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToRun = { task, isDaily ->
                // 오늘의 연습을 마치면 과가 아니라 남은 연습이 보이는 곳으로 돌아간다.
                val leavingLesson = navOptions {
                    popUpTo<LessonScreenRoute> { inclusive = true }
                    launchSingleTop = true
                }
                navController.navigateToTrainingRunScreen(task, isDaily, if (isDaily) leavingLesson else singleTopRestoring)
            },
        )
        wrongAnswerNoteScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToRun = { task ->
                navController.navigateToTrainingRunScreen(task, isDaily = false, singleTopRestoring)
            },
        )
        practiceRoomScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToPracticeRun = { createdAtMillis ->
                navController.navigateToCustomPracticeRunScreen(createdAtMillis, singleTopRestoring)
            },
            navigateToPracticeEdit = { createdAtMillis ->
                navController.navigateToCustomPracticeEditScreen(createdAtMillis, singleTopRestoring)
            },
            navigateToExam = { stage ->
                navController.navigateToChoiceExamRunScreen(stage, singleTopRestoring)
            },
            navigateToStatistics = {
                navController.navigateToEarStatisticsScreen(singleTopRestoring)
            },
        )
        customPracticeEditScreen(
            navigateToBack = { navController.popBackStack() },
        )
        customPracticeRunScreen(
            navigateToBack = { navController.popBackStack() },
        )
        choiceExamRunScreen(
            navigateToBack = { navController.popBackStack() },
        )
        earStatisticsScreen(
            navigateToBack = { navController.popBackStack() },
        )
        trainingRunScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToNextTask = { task ->
                navController.navigateToDailyTask(
                    task,
                    navOptions {
                        popUpTo<TrainingRunScreenRoute> { inclusive = true }
                        launchSingleTop = true
                    },
                )
            },
        )
        absolutePitchScreen(
            navigateToBack = { navController.popBackStack() },
        )
        earTrainingScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToPitchTest = { test ->
                navController.navigateToPitchTestScreen(test, singleTopRestoring)
            },
            navigateToIntervalTest = {
                navController.navigateToIntervalTestScreen(singleTopRestoring)
            },
            navigateToChordKindTest = {
                navController.navigateToChordKindTestScreen(singleTopRestoring)
            },
            navigateToCadenceTest = {
                navController.navigateToCadenceTestScreen(singleTopRestoring)
            },
            navigateToBassLineTest = {
                navController.navigateToBassLineTestScreen(singleTopRestoring)
            },
            navigateToProgressionTest = {
                navController.navigateToProgressionTestScreen(singleTopRestoring)
            },
            navigateToMelodyChordTest = {
                navController.navigateToMelodyChordTestScreen(singleTopRestoring)
            },
            navigateToMelodyVariationTest = {
                navController.navigateToMelodyVariationTestScreen(singleTopRestoring)
            },
            navigateToMelodyDictationTest = {
                navController.navigateToMelodyDictationTestScreen(singleTopRestoring)
            },
            navigateToMeterTest = {
                navController.navigateToMeterTestScreen(singleTopRestoring)
            },
            navigateToRhythmTest = { test ->
                navController.navigateToRhythmTestScreen(test, singleTopRestoring)
            },
        )
        pitchTestScreen(
            navigateToBack = { navController.popBackStack() },
        )
        intervalTestScreen(
            navigateToBack = { navController.popBackStack() },
        )
        chordKindTestScreen(
            navigateToBack = { navController.popBackStack() },
        )
        cadenceTestScreen(
            navigateToBack = { navController.popBackStack() },
        )
        bassLineTestScreen(
            navigateToBack = { navController.popBackStack() },
        )
        progressionTestScreen(
            navigateToBack = { navController.popBackStack() },
        )
        melodyChordTestScreen(
            navigateToBack = { navController.popBackStack() },
        )
        melodyVariationTestScreen(
            navigateToBack = { navController.popBackStack() },
        )
        melodyDictationTestScreen(
            navigateToBack = { navController.popBackStack() },
        )
        meterTestScreen(
            navigateToBack = { navController.popBackStack() },
        )
        rhythmTestScreen(
            navigateToBack = { navController.popBackStack() },
        )
        karaokePitchScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToNoteEdit = { route ->
                navController.navigateToKaraokePitchEditScreen(route, singleTopRestoring)
            },
        )
        karaokePitchEditScreen(
            navigateToBack = { navController.popBackStack() },
        )
        lyricsSearchScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToLyricsEdit = { audioMediaId ->
                navController.navigateToLyricsEditScreen(audioMediaId, singleTopRestoring)
            },
            navigateToLyricsDetail = { audioMediaId, trackName, artistName, plainLyrics, syncedLyrics ->
                navController.navigateToLyricsDetailScreen(
                    audioMediaId = audioMediaId,
                    trackName = trackName,
                    artistName = artistName,
                    plainLyrics = plainLyrics,
                    syncedLyrics = syncedLyrics,
                    navOptions = singleTopRestoring,
                )
            },
        )
        lyricsDetailScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToLyricsViewer = { audioMediaId ->
                navController.popBackStack<LyricsSearchScreenRoute>(inclusive = true)
                navController.navigateToLyricsViewerScreen(audioMediaId, singleTopRestoring)
            },
        )
        if (EditionFeatures.KARAOKE_NUMBER_SEARCH) {
            karaokeSearchScreen(
                navigateToBack = { navController.popBackStack() },
            )
        }

        settingGraph(
            navigateToBack = { navController.popBackStack() },
            navigateToStep = {
                navController.navigateToStepScreen(singleTopRestoring)
            },
            navigateToAppLog = {
                navController.navigateToAppLogScreen(singleTopRestoring)
            },
            navigateToSecretPlaylistGuide = {
                navController.navigateToSettingSecretPlaylistGuideScreen(singleTopRestoring)
            },
            navigateToBackupRestore = {
                navController.navigateToSettingBackupRestoreScreen(singleTopRestoring)
            },
            navigateToOssLicenses = {
                navController.navigateToSettingOssLicensesScreen(singleTopRestoring)
            },
        ) {
            appLogScreen(
                navigateToBack = { navController.popBackStack() },
            )

            if (EditionFeatures.STEP_COUNT) {
                stepScreen(
                    navigateToBack = { navController.popBackStack() },
                )
            }

            settingBackupRestoreScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToRestoreSelect = {
                    navController.navigateToSettingBackupRestoreSelectScreen(singleTopRestoring)
                },
                navigateToRestorePreview = { fileName ->
                    navController.navigateToSettingBackupRestorePreviewScreen(fileName, singleTopRestoring)
                },
                navigateToDataMigrationSync = {
                    onDeepLink(DeepLinkConstants.UrlBuilder.dataMigrationSyncScreen())
                },
            )

            settingBackupRestoreSelectScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToRestorePreview = { fileName ->
                    navController.navigateToSettingBackupRestorePreviewScreen(fileName, singleTopRestoring)
                },
            )

            settingBackupRestorePreviewScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToBackupRestore = {
                    navController.popBackStack(SettingBackupRestoreScreenRoute, inclusive = false)
                },
            )

            settingOssLicensesScreen(
                navigateToBack = { navController.popBackStack() },
            )

            settingSecretPlaylistGuideScreen(
                navigateToBack = { navController.popBackStack() },
                navigateToTryEntry = {
                    onDeepLink(DeepLinkConstants.UrlBuilder.secretPlaylistEntryHint())
                },
            )
        }

        fileShareReceiveScreen(
            navigateToBack = { navController.popBackStack() },
        )

        dataMigrationShareScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToReceive = {
                navController.navigateToDataMigrationReceiveScreen(singleTopRestoring)
            },
            navigateToSync = {
                navController.navigateToDataMigrationSendScreen(MigrationShareKind.SYNC, singleTopRestoring)
            },
            navigateToPlaylistSelect = {
                navController.navigateToDataMigrationSharePlaylistScreen(singleTopRestoring)
            },
            navigateToAudioMediaSelect = {
                navController.navigateToDataMigrationShareAudioScreen(singleTopRestoring)
            },
            navigateToMelodyProjectSelect = {
                navController.navigateToDataMigrationShareMelodyProjectScreen(singleTopRestoring)
            },
        )

        dataMigrationSharePlaylistScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToSend = { playlistIdList ->
                navController.navigateToDataMigrationSendScreen(
                    kind = MigrationShareKind.PLAYLIST,
                    navOptions = singleTopRestoring,
                    idList = playlistIdList,
                )
            },
        )

        dataMigrationShareAudioScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToSend = { audioMediaIdList ->
                navController.navigateToDataMigrationSendScreen(
                    kind = MigrationShareKind.AUDIO_MEDIA,
                    navOptions = singleTopRestoring,
                    idList = audioMediaIdList,
                )
            },
        )

        dataMigrationShareMelodyProjectScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToSend = { projectIdList ->
                navController.navigateToDataMigrationSendScreen(
                    kind = MigrationShareKind.MELODY_PROJECT,
                    navOptions = singleTopRestoring,
                    idList = projectIdList,
                )
            },
        )

        dataMigrationSendScreen(
            navigateToBack = { navController.popBackStack() },
        )

        dataMigrationReceiveScreen(
            navigateToBack = { navController.popBackStack() },
        )

        deviceSaveScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToDeviceSaveSelect = { preselectedMediaId ->
                navController.navigateToDeviceSaveSelectScreen(preselectedMediaId, singleTopRestoring)
            },
        )

        deviceSaveSelectScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToAudioEdit = { audioMediaId ->
                navController.navigateToAudioEditScreen(audioMediaId, singleTopRestoring)
            },
        )

        playerDetailScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToAudioMediaDetail = { audioMediaId ->
                navController.navigateToAudioMediaDetailScreen(audioMediaId, singleTopRestoring)
            },
            navigateToAudioMediaInformationEdit = { audioMediaId ->
                navController.navigateToAudioMediaInformationEditScreen(audioMediaId, singleTopRestoring)
            },
            navigateToPlayingPlaylist = { playlistId, audioMediaId ->
                onDeepLink(DeepLinkConstants.UrlBuilder.playlistContentScreen(playlistId, audioMediaId))
            },
            navigateToLyricsSearch = { audioMediaId, query, durationSeconds, playbackDurationSeconds ->
                navController.navigateToLyricsSearchScreen(
                    audioMediaId,
                    query,
                    durationSeconds,
                    singleTopRestoring,
                    playbackDurationSeconds,
                )
            },
            navigateToLyricsViewer = { audioMediaId ->
                navController.navigateToLyricsViewerScreen(audioMediaId, singleTopRestoring)
            },
            navigateToListeningMode = {
                navController.navigateToListeningModeScreen(singleTopRestoring)
            },
        )
        listeningModeScreen(
            navigateToBack = { navController.popBackStack() },
        )
        lyricsViewerScreen(
            navigateToBack = { navController.popBackStack() },
            navigateToLyricsEdit = { audioMediaId ->
                navController.navigateToLyricsEditScreen(audioMediaId, singleTopRestoring)
            },
            navigateToPlayerDetail = {
                navController.navigateToPlayerDetailScreen(singleTopRestoring)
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
            navController.navigateToSettingScreen(singleTopRestoring)
        }
        NavigationEvent.NavigateToSettingAppLog -> {
            navController.navigateToAppLogScreen(singleTopRestoring)
        }
        NavigationEvent.NavigateToMainAddAudioTab -> {
            navController.navigateToMainScreen(
                MainTabItem.AddAudio,
                singleTopRestoring,
            )
        }
        NavigationEvent.NavigateToDataMigrationShare -> {
            navController.navigateToDataMigrationShareScreen(singleTopRestoring)
        }
        NavigationEvent.NavigateToDataMigrationSync -> {
            navController.navigateToDataMigrationSendScreen(MigrationShareKind.SYNC, singleTopRestoring)
        }
        NavigationEvent.NavigateToStep -> {
            navController.navigateToStepScreen(singleTopRestoring)
        }
        is NavigationEvent.NavigateToMainDownloadTab -> {
            navController.navigateToMainScreen(
                MainTabItem.Search,
                singleTopRestoring,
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
                singleTopRestoring,
            )
        }
        is NavigationEvent.NavigateToPlaylistContent -> {
            navController.navigateToPlaylistDetailScreen(
                navigationEvent.playlistId,
                navigationEvent.focusAudioMediaId,
                singleTopRestoring,
            )
        }
        is NavigationEvent.NavigateToPlaylistAdd -> {
            navController.navigateToPlaylistAddScreen(
                navigationEvent.playlistId,
                singleTopRestoring,
            )
        }
        is NavigationEvent.NavigateToAudioMedia -> {
            navController.navigateToAudioMediaDetailScreen(
                navigationEvent.audioMediaId,
                singleTopRestoring,
            )
        }
        is NavigationEvent.NavigateToLyricsViewer -> {
            navController.navigateToLyricsViewerScreen(
                navigationEvent.audioMediaId,
                singleTopRestoring,
            )
        }
        NavigationEvent.NavigateToPlayer -> {
            navController.navigateToPlayerDetailScreen(singleTopRestoring)
        }
    }
}

/** 새 과는 무엇을 배우는지부터 보여 주고, 이미 배운 것은 바로 푼다. */
private fun NavController.navigateToDailyTask(task: TrainingTask, navOptions: NavOptions) =
    if (task is TrainingTask.Lesson) {
        navigateToLessonScreen(task.lesson, isDaily = true, navOptions)
    } else {
        navigateToTrainingRunScreen(task, isDaily = true, navOptions)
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

