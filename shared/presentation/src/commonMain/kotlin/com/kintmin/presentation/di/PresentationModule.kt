package com.kintmin.presentation.di

import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.audio_media.port.RefreshQueuedAudioMediaInfo
import com.kintmin.presentation.app_scope.BadgeAwarder
import com.kintmin.presentation.app_scope.ListenHistoryRecorder
import com.kintmin.presentation.app_scope.NotificationNotice
import com.kintmin.presentation.app_scope.PlaybackLog
import com.kintmin.presentation.app_scope.RefreshQueuedAudioMediaInfoImpl
import com.kintmin.presentation.app_scope.RepeatRangeRunner
import com.kintmin.presentation.app_scope.SecretModeRunner
import com.kintmin.presentation.app_scope.SleepTimerRunner
import com.kintmin.presentation.app_scope.UnavailableAudioRecorder
import com.kintmin.presentation.app_scope.WorkResultToasts
import com.kintmin.presentation.AppViewModel
import com.kintmin.presentation.ui.audio_add.AudioAddViewModel
import com.kintmin.presentation.ui.audio_edit.AudioEditViewModel
import com.kintmin.presentation.ui.chord_studio.ChordStudioViewModel
import com.kintmin.presentation.ui.ear_training.absolute_pitch.AbsolutePitchViewModel
import com.kintmin.presentation.ui.ear_training.arcade.ArcadeViewModel
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunViewModel
import com.kintmin.presentation.ui.ear_training.bass_line_test.BassLineTestViewModel
import com.kintmin.presentation.ui.ear_training.cadence_test.CadenceTestViewModel
import com.kintmin.presentation.ui.ear_training.choice_exam_run.ChoiceExamRunViewModel
import com.kintmin.presentation.ui.ear_training.chord_kind_test.ChordKindTestViewModel
import com.kintmin.presentation.ui.ear_training.custom_practice_edit.CustomPracticeEditViewModel
import com.kintmin.presentation.ui.ear_training.custom_practice_run.CustomPracticeRunViewModel
import com.kintmin.presentation.ui.ear_training.ear_statistics.EarStatisticsViewModel
import com.kintmin.presentation.ui.ear_training.interval_test.IntervalTestViewModel
import com.kintmin.presentation.ui.ear_training.lesson.LessonViewModel
import com.kintmin.presentation.ui.ear_training.melody_chord_test.MelodyChordTestViewModel
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestViewModel
import com.kintmin.presentation.ui.ear_training.melody_variation_test.MelodyVariationTestViewModel
import com.kintmin.presentation.ui.ear_training.meter_test.MeterTestViewModel
import com.kintmin.presentation.ui.ear_training.pitch_test.PitchTestViewModel
import com.kintmin.presentation.ui.ear_training.practice_room.PracticeRoomViewModel
import com.kintmin.presentation.ui.ear_training.progression_test.ProgressionTestViewModel
import com.kintmin.presentation.ui.ear_training.rhythm_test.RhythmTestViewModel
import com.kintmin.presentation.ui.ear_training.sea_creature.SeaCreatureViewModel
import com.kintmin.presentation.ui.ear_training.training.TrainingViewModel
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunViewModel
import com.kintmin.presentation.ui.ear_training.wrong_answer_note.WrongAnswerNoteViewModel
import com.kintmin.presentation.ui.melody_edit.MelodyEditViewModel
import com.kintmin.presentation.ui.melody_edit.material.MelodyMaterialLoader
import com.kintmin.presentation.ui.melody_edit.song_picker.MelodySongPickerViewModel
import com.kintmin.presentation.ui.audio_media_detail.AudioMediaDetailViewModel
import com.kintmin.presentation.ui.audio_media_information_edit.AudioMediaInformationEditViewModel
import com.kintmin.presentation.ui.karaoke_pitch.KaraokePitchViewModel
import com.kintmin.presentation.ui.karaoke_pitch_edit.KaraokePitchEditViewModel
import com.kintmin.presentation.ui.karaoke_search.KaraokeSearchViewModel
import com.kintmin.presentation.ui.listening_mode.ListeningModeViewModel
import com.kintmin.presentation.ui.listening_mode.entry.ListeningModeEntry
import com.kintmin.presentation.ui.lyrics_detail.LyricsDetailViewModel
import com.kintmin.presentation.ui.lyrics_edit.LyricsEditViewModel
import com.kintmin.presentation.ui.lyrics_search.LyricsSearchViewModel
import com.kintmin.presentation.ui.lyrics_viewer.LyricsViewerViewModel
import com.kintmin.presentation.ui.main.MainViewModel
import com.kintmin.presentation.ui.main.floating_action.MainFloatingActionViewModel
import com.kintmin.presentation.ui.main.music_lab.MusicLabViewModel
import com.kintmin.presentation.ui.music_making.MelodyProjectsViewModel
import com.kintmin.presentation.ui.my_music.MyMusicViewModel
import com.kintmin.presentation.ui.main.playlist.PlaylistViewModel
import com.kintmin.presentation.ui.main.youtube_search.YoutubeDownloadViewModel
import com.kintmin.presentation.ui.my_music_audio_list.MyMusicAudioListViewModel
import com.kintmin.presentation.ui.player_bar.PlayerBarViewModel
import com.kintmin.presentation.ui.player_detail.PlayerDetailViewModel
import com.kintmin.presentation.ui.playlist_add.PlaylistAddViewModel
import com.kintmin.presentation.ui.playlist_detail.header.PlaylistDetailHeaderViewModel
import com.kintmin.presentation.ui.playlist_detail.list.PlaylistDetailListViewModel
import com.kintmin.presentation.ui.playlist_download.PlaylistDownloadViewModel
import com.kintmin.presentation.ui.playlist_edit.list.PlaylistEditListViewModel
import com.kintmin.presentation.ui.secret_playlist.SecretPlaylistViewModel
import com.kintmin.presentation.ui.setting.SettingViewModel
import com.kintmin.presentation.ui.setting.app_log.AppLogViewModel
import com.kintmin.presentation.ui.setting.backup_restore.SettingBackupRestoreViewModel
import com.kintmin.presentation.ui.setting.backup_restore_preview.SettingBackupRestorePreviewViewModel
import com.kintmin.presentation.ui.setting.backup_restore_select.SettingBackupRestoreSelectViewModel
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationReceiveViewModel
import com.kintmin.presentation.ui.data_migration_send.DataMigrationSendViewModel
import com.kintmin.presentation.ui.data_migration_share.DataMigrationShareViewModel
import com.kintmin.presentation.ui.data_migration_share_audio.DataMigrationShareAudioViewModel
import com.kintmin.presentation.ui.data_migration_share_melody_project.DataMigrationShareMelodyProjectViewModel
import com.kintmin.presentation.ui.data_migration_share_playlist.DataMigrationSharePlaylistViewModel
import com.kintmin.presentation.ui.device_save_select.DeviceSaveSelectViewModel
import com.kintmin.presentation.ui.file_share_receive.FileShareReceiveViewModel
import com.kintmin.presentation.ui.step.StepViewModel
import com.kintmin.presentation.ui.thumbnail_edit.ThumbnailEditViewModel
import com.kintmin.presentation.ui.year_in_listening.YearInListeningViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.Qualifier
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** 화면보다 오래 사는 일의 scope. 재생 포트 구현이 양 플랫폼 모두 메인 스레드 전용이라 메인이다. */
val AppScope: Qualifier = named("AppScope")

val presentationModule: Module = module {
    single(AppScope) { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    single { SleepTimerRunner(get(), get(), get(), scope = get(AppScope)) }
    single { RepeatRangeRunner(get(), get(AppScope)) }
    single { ListenHistoryRecorder(get(), get(), scope = get(AppScope)) }
    single { UnavailableAudioRecorder(get(), get(AppScope)) }
    single { SecretModeRunner(get(), get(), get(), get(), get(), get(), scope = get(AppScope)) }
    single<RefreshQueuedAudioMediaInfo> { RefreshQueuedAudioMediaInfoImpl(get(), get(), get(AppScope)) }
    single { NotificationNotice(get(), get(), get(AppScope)) }
    single { WorkResultToasts() }
    // 지연 생성하면 첫 재생 로그가 자기 자신을 만들면서 찍혀, 비밀 곡 목록이 아직 비어 있다.
    single(createdAtStart = true) { PlaybackLog(get(), get(), get(AppScope)) }
    // 꺼내 쓰는 곳이 없어 미리 만들지 않으면 돌지 않는다.
    single(createdAtStart = true) { BadgeAwarder(get(), get(AppScope)) }
    factory { ListeningModeEntry(get(), get(), get()) }

    viewModelOf(::AppViewModel)
    viewModelOf(::ThumbnailEditViewModel)
    if (EditionFeatures.STEP_COUNT) {
        viewModelOf(::StepViewModel)
    }
    viewModelOf(::MyMusicViewModel)
    viewModelOf(::MyMusicAudioListViewModel)
    viewModel { YearInListeningViewModel(get()) }
    viewModelOf(::SettingViewModel)
    viewModelOf(::AudioAddViewModel)
    viewModelOf(::PlayerBarViewModel)
    viewModelOf(::FileShareReceiveViewModel)
    viewModelOf(::DataMigrationSendViewModel)
    viewModelOf(::DataMigrationShareViewModel)
    viewModelOf(::DataMigrationSharePlaylistViewModel)
    viewModelOf(::DataMigrationShareAudioViewModel)
    viewModelOf(::DataMigrationShareMelodyProjectViewModel)
    viewModelOf(::DataMigrationReceiveViewModel)
    viewModelOf(::SettingBackupRestoreViewModel)
    viewModelOf(::SettingBackupRestoreSelectViewModel)
    viewModelOf(::SettingBackupRestorePreviewViewModel)
    if (EditionFeatures.YOUTUBE) {
        viewModelOf(::PlaylistDownloadViewModel)
    }
    viewModelOf(::DeviceSaveSelectViewModel)
    viewModelOf(::AppLogViewModel)
    viewModelOf(::PlayerDetailViewModel)
    viewModelOf(::ListeningModeViewModel)
    viewModelOf(::MainFloatingActionViewModel)
    viewModelOf(::PlaylistViewModel)
    viewModelOf(::SecretPlaylistViewModel)
    viewModelOf(::MainViewModel)
    viewModelOf(::AudioEditViewModel)
    viewModelOf(::AudioMediaDetailViewModel)
    viewModelOf(::AudioMediaInformationEditViewModel)
    viewModelOf(::LyricsSearchViewModel)
    if (EditionFeatures.KARAOKE_NUMBER_SEARCH) {
        viewModelOf(::KaraokeSearchViewModel)
    }
    viewModelOf(::ChordStudioViewModel)
    viewModelOf(::MusicLabViewModel)
    viewModelOf(::SeaCreatureViewModel)
    viewModelOf(::ArcadeViewModel)
    viewModelOf(::ArcadeRunViewModel)
    viewModelOf(::TrainingViewModel)
    viewModelOf(::LessonViewModel)
    viewModelOf(::WrongAnswerNoteViewModel)
    viewModelOf(::TrainingRunViewModel)
    viewModelOf(::PracticeRoomViewModel)
    viewModelOf(::CustomPracticeEditViewModel)
    viewModelOf(::CustomPracticeRunViewModel)
    viewModelOf(::ChoiceExamRunViewModel)
    viewModelOf(::EarStatisticsViewModel)
    viewModelOf(::AbsolutePitchViewModel)
    viewModelOf(::PitchTestViewModel)
    viewModelOf(::IntervalTestViewModel)
    viewModelOf(::ChordKindTestViewModel)
    viewModelOf(::CadenceTestViewModel)
    viewModelOf(::BassLineTestViewModel)
    viewModelOf(::ProgressionTestViewModel)
    viewModelOf(::MelodyChordTestViewModel)
    viewModelOf(::MelodyVariationTestViewModel)
    viewModelOf(::MelodyDictationTestViewModel)
    viewModelOf(::MeterTestViewModel)
    viewModelOf(::RhythmTestViewModel)
    viewModelOf(::MelodyProjectsViewModel)
    factoryOf(::MelodyMaterialLoader)
    viewModelOf(::MelodySongPickerViewModel)
    viewModel {
        MelodyEditViewModel(
            get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(),
            autoSaveScope = get(AppScope),
        )
    }
    viewModelOf(::KaraokePitchViewModel)
    viewModelOf(::KaraokePitchEditViewModel)
    viewModelOf(::LyricsDetailViewModel)
    viewModelOf(::LyricsEditViewModel)
    viewModelOf(::LyricsViewerViewModel)
    if (EditionFeatures.YOUTUBE) {
        viewModelOf(::YoutubeDownloadViewModel)
    }
    viewModelOf(::PlaylistDetailHeaderViewModel)
    viewModelOf(::PlaylistDetailListViewModel)
    viewModelOf(::PlaylistEditListViewModel)
    viewModelOf(::PlaylistAddViewModel)
}
