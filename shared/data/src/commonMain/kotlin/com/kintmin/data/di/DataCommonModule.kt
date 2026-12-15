package com.kintmin.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.kintmin.data.device.appInstallerExtension
import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.DatastoreUtilImpl
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.log.SentryAppLog
import com.kintmin.data.remote.client.createHttpClient
import com.kintmin.data.remote.client.data_source.GitHubReleaseDataSource
import com.kintmin.data.remote.client.data_source.HttpDataSource
import com.kintmin.data.remote.client.data_source.KaraokeDataSource
import com.kintmin.data.remote.client.data_source.LyricsDataSource
import com.kintmin.data.remote.client.data_source.YoutubePlayerDataSource
import com.kintmin.data.remote.client.data_source.YoutubePlaylistDataSource
import com.kintmin.data.remote.client.data_source_impl.GitHubReleaseDataSourceImpl
import com.kintmin.data.remote.client.data_source_impl.HttpDataSourceImpl
import com.kintmin.data.remote.client.data_source_impl.KaraokeDataSourceImpl
import com.kintmin.data.remote.client.data_source_impl.LyricsDataSourceImpl
import com.kintmin.data.remote.client.data_source_impl.YoutubePlayerDataSourceImpl
import com.kintmin.data.remote.client.data_source_impl.YoutubePlaylistDataSourceImpl
import com.kintmin.data.remote.client.youtube.InProcessAudioTransfer
import com.kintmin.data.remote.client.youtube.InProcessYoutubeAudioDownloader
import com.kintmin.data.repository_impl.*
import com.kintmin.domain.app_log.repository.AppLogRepository
import com.kintmin.domain.app_log.usecase.*
import com.kintmin.domain.app_setting.repository.AppSettingRepository
import com.kintmin.domain.app_setting.usecase.*
import com.kintmin.domain.app_update.repository.AppUpdateRepository
import com.kintmin.domain.app_update.usecase.*
import com.kintmin.domain.audio_edit.repository.AudioEditRepository
import com.kintmin.domain.audio_edit.usecase.*
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.usecase.*
import com.kintmin.domain.audio_media.usecase.FetchRecentAudioMediaFlowUseCase
import com.kintmin.domain.audio_play_setting.repository.AudioPlaySettingRepository
import com.kintmin.domain.audio_play_setting.usecase.*
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.audio_track.usecase.*
import com.kintmin.domain.audio_track.usecase.GetFirstLandedPlaylistUseCase
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.backup.usecase.*
import com.kintmin.domain.common_usecase.BuildSongSearchQueryUseCase
import com.kintmin.domain.common_usecase.FetchLoadBalancingDelaySecondUseCase
import com.kintmin.domain.data_migration.repository.DataMigrationRepository
import com.kintmin.domain.data_migration.usecase.*
import com.kintmin.domain.device.repository.DeviceStatusRepository
import com.kintmin.domain.device.usecase.FetchConnectionStatusUseCase
import com.kintmin.domain.file_share.usecase.CreatePcUploadHandlerUseCase
import com.kintmin.domain.file_share.usecase.FetchPcFileShareServerRunningUseCase
import com.kintmin.domain.file_share.usecase.StartPcFileShareServerUseCase
import com.kintmin.domain.file_share.usecase.StopPcFileShareServerUseCase
import com.kintmin.domain.karaoke.repository.KaraokeRepository
import com.kintmin.domain.karaoke.usecase.*
import com.kintmin.domain.karaoke_pitch.repository.KaraokePitchRepository
import com.kintmin.domain.karaoke_pitch.usecase.AnalyzeKaraokePitchUseCase
import com.kintmin.domain.karaoke_pitch.usecase.GetKaraokePitchStatusUseCase
import com.kintmin.domain.karaoke_pitch.usecase.SaveKaraokePitchNotesUseCase
import com.kintmin.domain.karaoke_pitch.usecase.SegmentPitchNotesUseCase
import com.kintmin.domain.listening_mode.repository.ListeningModeSessionRepository
import com.kintmin.domain.listening_mode.usecase.EndListeningModeSessionUseCase
import com.kintmin.domain.listening_mode.usecase.ReportAbnormalListeningModeExitUseCase
import com.kintmin.domain.listening_mode.usecase.StartListeningModeSessionUseCase
import com.kintmin.domain.listening_stats.repository.ListeningStatsRepository
import com.kintmin.domain.listening_stats.usecase.GetListenedAudioMediaListUseCase
import com.kintmin.domain.listening_stats.usecase.GetMyMusicOverviewUseCase
import com.kintmin.domain.listening_stats.usecase.GetYearInListeningUseCase
import com.kintmin.domain.lyrics.repository.LyricsRepository
import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository
import com.kintmin.domain.lyrics.usecase.*
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.playlist.usecase.*
import com.kintmin.domain.playlist_download.usecase.DownloadYoutubePlaylistUseCase
import com.kintmin.domain.playlist_download.usecase.PreviewPlaylistDownloadUseCase
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import com.kintmin.domain.secret_mode.usecase.EndSecretModeUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretAudioMediaIdListFlowUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeEnabledFlowUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeMinutesFlowUseCase
import com.kintmin.domain.secret_mode.usecase.IsSecretAudioMediaUseCase
import com.kintmin.domain.secret_mode.usecase.StartSecretModeUseCase
import com.kintmin.domain.secret_mode.usecase.UpdateSecretModeMinutesUseCase
import com.kintmin.domain.step.repository.StepRepository
import com.kintmin.domain.step.usecase.*
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository
import com.kintmin.domain.thumbnail_edit.usecase.*
import com.kintmin.domain.user.repository.UserRepository
import com.kintmin.domain.user.usecase.FetchUserIdUseCase
import com.kintmin.domain.user.usecase.RegisterUserUseCase
import com.kintmin.log.AppLog
import io.ktor.client.HttpClient
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val dataCommonModule: Module = module {
    single<HttpClient> { createHttpClient() }
    single<HttpDataSource> { HttpDataSourceImpl(get()) }
    single<LyricsDataSource> { LyricsDataSourceImpl(get()) }
    single<KaraokeDataSource> { KaraokeDataSourceImpl(get()) }
    single<GitHubReleaseDataSource> { GitHubReleaseDataSourceImpl(get()) }
    single<YoutubePlayerDataSource> { YoutubePlayerDataSourceImpl(get()) }
    single<YoutubePlaylistDataSource> { YoutubePlaylistDataSourceImpl(get()) }
    single { InProcessAudioTransfer(get()) }
    single { InProcessYoutubeAudioDownloader(get(), get(), get()) }
    single<DatastoreUtil> { DatastoreUtilImpl(get<DataStore<Preferences>>()) }

    single { get<JellyTubeDatabase>().audioMediaDao() }
    single { get<JellyTubeDatabase>().playlistDao() }
    single { get<JellyTubeDatabase>().playlistTrackDao() }
    single { get<JellyTubeDatabase>().stepDao() }
    single { get<JellyTubeDatabase>().listenEventDao() }
    single { get<JellyTubeDatabase>().audioEditProjectDao() }
    single { get<JellyTubeDatabase>().karaokePitchDao() }
    single { get<JellyTubeDatabase>().thumbnailEditProjectDao() }
    singleOf(::AudioMediaFacade)

    singleOf(::AppLogRepositoryImpl) bind AppLogRepository::class
    singleOf(::SentryAppLog) bind AppLog::class
    singleOf(::AppSettingRepositoryImpl) bind AppSettingRepository::class
    single<ListeningModeSessionRepository> { ListeningModeSessionRepositoryImpl(get()) }
    singleOf(::AudioEditRepositoryImpl) bind AudioEditRepository::class
    singleOf(::AudioMediaRepositoryImpl) bind AudioMediaRepository::class
    singleOf(::AudioPlaySettingRepositoryImpl) bind AudioPlaySettingRepository::class
    singleOf(::AudioTrackRepositoryImpl) bind AudioTrackRepository::class
    singleOf(::BackupRepositoryImpl) bind BackupRepository::class
    singleOf(::DataMigrationRepositoryImpl) bind DataMigrationRepository::class
    singleOf(::DeviceStatusRepositoryImpl) bind DeviceStatusRepository::class
    singleOf(::ListeningStatsRepositoryImpl) bind ListeningStatsRepository::class
    singleOf(::LyricsRepositoryImpl) bind LyricsRepository::class
    singleOf(::LyricsTranslationRepositoryImpl) bind LyricsTranslationRepository::class
    singleOf(::KaraokeRepositoryImpl) bind KaraokeRepository::class
    single<KaraokePitchRepository> { KaraokePitchRepositoryImpl(client = get(), estimator = get(), karaokePitchDao = get()) }
    single<AppUpdateRepository> { AppUpdateRepositoryImpl(get(), get(), appInstallerExtension) }
    singleOf(::PlaylistRepositoryImpl) bind PlaylistRepository::class
    singleOf(::SecretModeRepositoryImpl) bind SecretModeRepository::class
    singleOf(::StepRepositoryImpl) bind StepRepository::class
    singleOf(::ThumbnailEditRepositoryImpl) bind ThumbnailEditRepository::class
    singleOf(::UserRepositoryImpl) bind UserRepository::class

    factoryOf(::FetchAppLogDateListUseCase)
    factoryOf(::FetchAppLogLineListUseCase)
    factoryOf(::FetchAppLogFileFullPathsUseCase)
    factoryOf(::FetchIsStepEnabledFlowUseCase)
    factoryOf(::FetchHomeNoticeShownUseCase)
    factoryOf(::MarkNotificationNoticeShownUseCase)
    factoryOf(::MarkBackupNoticeShownUseCase)
    factoryOf(::FetchPlaylistIdOnDownloadFlowUseCase)
    factoryOf(::FetchShouldInsertAtTopOnDownloadFlowUseCase)
    factoryOf(::UpdateIsStepEnabledUseCase)
    factoryOf(::FetchPlaylistViewModeFlowUseCase)
    factoryOf(::UpdatePlaylistViewModeUseCase)
    factoryOf(::FetchListeningModeLayoutFlowUseCase)
    factoryOf(::StartListeningModeSessionUseCase)
    factoryOf(::EndListeningModeSessionUseCase)
    factoryOf(::ReportAbnormalListeningModeExitUseCase)
    factoryOf(::UpdateListeningModeLayoutUseCase)
    factoryOf(::UpdatePlaylistIdOnDownloadUseCase)
    factoryOf(::FetchDownloadTargetPlaylistsFlowUseCase)
    factoryOf(::UpdateShouldInsertAtTopOnDownloadUseCase)
    factoryOf(::ExtractAudioWaveformUseCase)
    factoryOf(::ApplyAudioEditUseCase)
    factoryOf(::FetchThumbnailEditSessionUseCase)
    factoryOf(::ApplyThumbnailEditUseCase)
    factoryOf(::ObserveHasThumbnailEditUseCase)
    factoryOf(::ImportThumbnailImageUseCase)
    factoryOf(::SaveAudioEditUseCase)
    factoryOf(::FetchAudioEditTimelineUseCase)
    factoryOf(::ObserveAudioEditSavingUseCase)
    factoryOf(::FetchSavingAudioMediaIdsFlowUseCase)
    factoryOf(::ReserveAudioEditSaveUseCase)
    factoryOf(::ReleaseAudioEditSaveUseCase)
    factoryOf(::MeasureAudioDurationUseCase)
    factoryOf(::RevertAudioEditUseCase)
    factoryOf(::SaveEditedAudioAsNewMediaUseCase)

    factoryOf(::OpenMigrationSendUseCase)
    factoryOf(::CloseMigrationSendUseCase)
    factoryOf(::FetchMigrationSendStatusUseCase)
    factoryOf(::ExportMigrationDataUseCase)
    factoryOf(::FetchShareablePlaylistListFlowUseCase)
    factoryOf(::FetchShareableAudioMediaListFlowUseCase)
    factoryOf(::ResolveMigrationFilePathUseCase)
    factoryOf(::PairMigrationSourceUseCase)
    factoryOf(::ImportMigrationDataUseCase)
    factoryOf(::ReceiveMigrationDataUseCase)
    factoryOf(::ClearMigrationStagingUseCase)
    factoryOf(::ClearStaleMigrationStagingUseCase)

    factoryOf(::BackupNowUseCase)
    factoryOf(::BackupIfDueUseCase)
    factoryOf(::RegisterBackupFolderUseCase)
    factoryOf(::FetchBackupStatusFlowUseCase)
    factoryOf(::FetchFolderBackupsUseCase)
    factoryOf(::RecordBackupFailureUseCase)
    factoryOf(::ReadFolderBackupUseCase)
    factoryOf(::CountUnrestorableAudioMediasUseCase)
    factoryOf(::PreviewRestoreUseCase)
    factoryOf(::RestoreBackupUseCase)
    factoryOf(::FetchConnectionStatusUseCase)

    factoryOf(::PreviewPlaylistDownloadUseCase)
    factoryOf(::DownloadYoutubePlaylistUseCase)

    factoryOf(::CleanupAnomalousDataUseCase)
    factoryOf(::DeleteAudioMediaListUseCase)
    factoryOf(::DeleteAudioMediaUseCase)
    factoryOf(::DownloadAudioMediaUseCase)
    factoryOf(::FindOwnedAudioMediaPlaceUseCase)
    factoryOf(::ExportAudioMediaListToDeviceUseCase)
    factoryOf(::FetchAllAudioMediaListFlowUseCase)
    factoryOf(::FetchAudioFileSizeUseCase)
    factoryOf(::FetchAudioFileExtUseCase)
    factoryOf(::FetchImageFileInfoUseCase)
    factoryOf(::ImportSharedAudioMediaUseCase)
    factoryOf(::RegisterDeviceAudioUseCase)
    factoryOf(::MoveAudioMediaToDeviceUseCase)
    factoryOf(::FetchDeviceAudioFoldersUseCase)
    factoryOf(::FetchPickedFolderAudioUseCase)
    factoryOf(::CheckAudioPlayableUseCase)
    factoryOf(::RecordAudioAvailabilityUseCase)
    factoryOf(::ImportUploadedAudioMediaUseCase)
    factoryOf(::ValidateUploadedAudioFileNameUseCase)
    factoryOf(::CreatePcUploadHandlerUseCase)
    factoryOf(::StartPcFileShareServerUseCase)
    factoryOf(::StopPcFileShareServerUseCase)
    factoryOf(::FetchPcFileShareServerRunningUseCase)
    factoryOf(::UpdateAudioMediaImageUseCase)
    factoryOf(::ResetAudioMediaImageUseCase)
    factoryOf(::ReplaceAudioMediaImageUseCase)
    factoryOf(::UpdateAudioMediaUseCase)
    factoryOf(::SearchLyricsUseCase)
    factoryOf(::BuildSongSearchQueryUseCase)
    factoryOf(::SortLyricsSearchResultsUseCase)
    factoryOf(::MatchLyricsTrackNameUseCase)
    factoryOf(::ApplyLyricsToAudioMediaUseCase)
    factoryOf(::FetchRecentAudioMediaFlowUseCase)
    factoryOf(::GetFirstLandedPlaylistUseCase)
    factoryOf(::DownloadLyricsForAudioMediaUseCase)
    factoryOf(::GetAudioMediaLyricsUseCase)
    factoryOf(::DeleteAudioMediaLyricsUseCase)
    factoryOf(::ParseLyricsUseCase)
    factoryOf(::GetParsedLyricsUseCase)
    factoryOf(::GetPlaybackLyricsUseCase)
    factoryOf(::SaveEditedLyricsUseCase)
    factoryOf(::SerializeLyricsUseCase)
    factoryOf(::DetectLyricsLanguageUseCase)
    factoryOf(::CreateLyricsVariantUseCase)
    factoryOf(::IsLyricsTranslationSupportedUseCase)
    factoryOf(::GetLyricsVariantUseCase)
    factoryOf(::SplitLyricsByNewlineUseCase)
    factoryOf(::CheckAppUpdateUseCase)
    factoryOf(::CheckAppUpdateOncePerDayUseCase)
    factoryOf(::IgnoreAppUpdateUseCase)
    factoryOf(::SearchKaraokeUseCase)
    factoryOf(::ApplyKaraokeNumberToAudioMediaUseCase)
    factoryOf(::DeleteAudioMediaKaraokeNumberUseCase)
    factoryOf(::SegmentPitchNotesUseCase)
    factoryOf(::GetKaraokePitchStatusUseCase)
    factoryOf(::AnalyzeKaraokePitchUseCase)
    factoryOf(::SaveKaraokePitchNotesUseCase)
    factoryOf(::FetchIsPlaybackRepeatingFlowUseCase)
    factoryOf(::FetchIsPlaybackShufflingFlowUseCase)
    factoryOf(::FetchPlaybackPitchSemitoneFlowUseCase)
    factoryOf(::FetchPlaybackSpeedFlowUseCase)
    factoryOf(::UpdateIsPlaybackShufflingUseCase)
    factoryOf(::UpdatePlaybackPitchSemitoneUseCase)
    factoryOf(::UpdatePlaybackRepeatingUseCase)
    factoryOf(::UpdatePlaybackSpeedUseCase)
    factoryOf(::FetchSleepTimerMinutesFlowUseCase)
    factoryOf(::FetchSleepTimerAnnouncementMediaIdFlowUseCase)
    factoryOf(::FetchSleepTimerAnnouncementOptionsFlowUseCase)
    factoryOf(::UpdateSleepTimerMinutesUseCase)
    factoryOf(::UpdateSleepTimerAnnouncementMediaIdUseCase)
    factoryOf(::AddAudioMediaListToPlaylistUseCase)
    factoryOf(::DeleteAudioTrackListUseCase)
    factoryOf(::ToggleFavoriteUseCase)
    factoryOf(::FetchAudioMediaDetailFlowUseCase)
    factoryOf(::FetchAudioMediaListFlowUseCase)
    factoryOf(::FetchAudioMediaListToAddTrackFlowUseCase)
    factoryOf(::UpdateTrackSequenceUseCase)
    factoryOf(::FetchLoadBalancingDelaySecondUseCase)
    factoryOf(::EnsureSystemPlaylistsUseCase)
    factoryOf(::FetchSecretModeEnabledFlowUseCase)
    factoryOf(::StartSecretModeUseCase)
    factoryOf(::EndSecretModeUseCase)
    factoryOf(::FetchSecretModeMinutesFlowUseCase)
    factoryOf(::FetchSecretAudioMediaIdListFlowUseCase)
    factoryOf(::IsSecretAudioMediaUseCase)
    factoryOf(::UpdateSecretModeMinutesUseCase)
    factoryOf(::FetchPlaylistsByTypeUseCase)
    factoryOf(::AddNewPlaylistUseCase)
    factoryOf(::DeletePlaylistUseCase)
    factoryOf(::DeletePlaylistWithTracksUseCase)
    factoryOf(::FetchAllPlaylistFlowUseCase)
    factoryOf(::FetchLibraryEmptyFlowUseCase)
    factoryOf(::FetchPlaylistFlowUseCase)
    factoryOf(::GetPlaylistUseCase)
    factoryOf(::UpdatePlaylistDescriptionUseCase)
    factoryOf(::UpdatePlaylistTitleUseCase)
    factoryOf(::UpdatePlaylistImageUseCase)
    factoryOf(::ResetPlaylistImageUseCase)
    factoryOf(::UpdatePlaylistSequenceUseCase)
    factoryOf(::BackupStepSensorUseCase)
    factoryOf(::CalculateStepCountUseCase)
    factoryOf(::GetAccelerateStepUseCase)
    factoryOf(::GetHalfHourlyStepsUseCase)
    factoryOf(::GetLastStepDataSinceUseCase)
    factoryOf(::GetMonthlyDailyStepsUseCase)
    factoryOf(::GetMyMusicOverviewUseCase)
    factoryOf(::GetListenedAudioMediaListUseCase)
    factoryOf(::GetYearInListeningUseCase)
    factoryOf(::GetStepCountUseCase)
    factoryOf(::ReplaceStepSensorsUseCase)
    factoryOf(::ResetDataOncePerDayUseCase)
    factoryOf(::UpdateAccelerateStepUseCase)
    factoryOf(::WriteSlotRowUseCase)
    factoryOf(::RegisterUserUseCase)
    factoryOf(::FetchUserIdUseCase)
}
