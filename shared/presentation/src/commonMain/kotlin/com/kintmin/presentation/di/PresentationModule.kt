package com.kintmin.presentation.di

import com.kintmin.domain.audio_media.port.RefreshQueuedAudioMediaInfo
import com.kintmin.presentation.listening_stats.ListeningRecorder
import com.kintmin.presentation.navigation.AppViewModel
import com.kintmin.presentation.playback_log.PlaybackLog
import com.kintmin.presentation.playback_queue.RefreshQueuedAudioMediaInfoImpl
import com.kintmin.presentation.playback_queue.UnavailableAudioRecorder
import com.kintmin.presentation.repeat_range.RepeatRangeRunner
import com.kintmin.presentation.secret_mode.ExternalSearchConsent
import com.kintmin.presentation.secret_mode.SecretModeRunner
import com.kintmin.presentation.sleep_timer.SleepTimerRunner
import com.kintmin.presentation.ui.audio_add.AudioAddViewModel
import com.kintmin.presentation.ui.audio_edit.AudioEditViewModel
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
import com.kintmin.presentation.ui.main.my_music.MyMusicViewModel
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
import com.kintmin.presentation.ui.setting.data_migration_receive.SettingDataMigrationReceiveViewModel
import com.kintmin.presentation.ui.setting.data_migration_send.SettingDataMigrationSendViewModel
import com.kintmin.presentation.ui.setting.data_migration_share.SettingDataMigrationShareViewModel
import com.kintmin.presentation.ui.setting.data_migration_share_audio.SettingDataMigrationShareAudioViewModel
import com.kintmin.presentation.ui.setting.data_migration_share_playlist.SettingDataMigrationSharePlaylistViewModel
import com.kintmin.presentation.ui.setting.device_save_select.SettingDeviceSaveSelectViewModel
import com.kintmin.presentation.ui.setting.file_share_receive.SettingFileShareReceiveViewModel
import com.kintmin.presentation.ui.step.StepViewModel
import com.kintmin.presentation.ui.thumbnail_edit.ThumbnailEditViewModel
import com.kintmin.presentation.ui.year_in_listening.YearInListeningViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val presentationModule: Module = module {
    single { SleepTimerRunner(get(), get(), get()) }
    single { RepeatRangeRunner(get()) }
    single { ListeningRecorder(get(), get()) }
    single { UnavailableAudioRecorder(get()) }
    single { SecretModeRunner(get(), get(), get(), get(), get(), get()) }
    single<RefreshQueuedAudioMediaInfo> { RefreshQueuedAudioMediaInfoImpl(get(), get()) }
    // 지연 생성하면 첫 재생 로그가 자기 자신을 만들면서 찍혀, 비밀 곡 목록이 아직 비어 있다.
    single(createdAtStart = true) { PlaybackLog(get(), get()) }
    // 화면마다 하나씩 — 고른 것은 그 화면에 머무는 동안만 유효하다.
    factory { ExternalSearchConsent(get()) }
    factory { ListeningModeEntry(get(), get(), get()) }

    viewModelOf(::AppViewModel)
    viewModelOf(::ThumbnailEditViewModel)
    viewModelOf(::StepViewModel)
    viewModelOf(::MyMusicViewModel)
    viewModelOf(::MyMusicAudioListViewModel)
    viewModel { YearInListeningViewModel(get()) }
    viewModelOf(::SettingViewModel)
    viewModelOf(::AudioAddViewModel)
    viewModelOf(::PlayerBarViewModel)
    viewModelOf(::SettingFileShareReceiveViewModel)
    viewModelOf(::SettingDataMigrationSendViewModel)
    viewModelOf(::SettingDataMigrationShareViewModel)
    viewModelOf(::SettingDataMigrationSharePlaylistViewModel)
    viewModelOf(::SettingDataMigrationShareAudioViewModel)
    viewModelOf(::SettingDataMigrationReceiveViewModel)
    viewModelOf(::SettingBackupRestoreViewModel)
    viewModelOf(::SettingBackupRestoreSelectViewModel)
    viewModelOf(::SettingBackupRestorePreviewViewModel)
    viewModelOf(::PlaylistDownloadViewModel)
    viewModelOf(::SettingDeviceSaveSelectViewModel)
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
    viewModelOf(::KaraokeSearchViewModel)
    viewModelOf(::KaraokePitchViewModel)
    viewModelOf(::KaraokePitchEditViewModel)
    viewModelOf(::LyricsDetailViewModel)
    viewModelOf(::LyricsEditViewModel)
    viewModelOf(::LyricsViewerViewModel)
    viewModelOf(::YoutubeDownloadViewModel)
    viewModelOf(::PlaylistDetailHeaderViewModel)
    viewModelOf(::PlaylistDetailListViewModel)
    viewModelOf(::PlaylistEditListViewModel)
    viewModelOf(::PlaylistAddViewModel)
}
