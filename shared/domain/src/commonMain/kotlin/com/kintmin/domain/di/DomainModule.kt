package com.kintmin.domain.di

import com.kintmin.domain.app_log.usecase.*
import com.kintmin.domain.app_setting.usecase.*
import com.kintmin.domain.app_update.usecase.*
import com.kintmin.domain.audio_edit.usecase.*
import com.kintmin.domain.audio_media.usecase.*
import com.kintmin.domain.audio_media.usecase.FetchRecentAudioMediaFlowUseCase
import com.kintmin.domain.audio_play_setting.usecase.*
import com.kintmin.domain.audio_track.usecase.*
import com.kintmin.domain.audio_track.usecase.GetFirstLandedPlaylistUseCase
import com.kintmin.domain.backup.usecase.*
import com.kintmin.domain.common_usecase.BuildSongSearchQueryUseCase
import com.kintmin.domain.common_usecase.FetchLoadBalancingDelaySecondUseCase
import com.kintmin.domain.data_migration.usecase.*
import com.kintmin.domain.device.usecase.FetchConnectionStatusUseCase
import com.kintmin.domain.file_share.usecase.CreatePcUploadHandlerUseCase
import com.kintmin.domain.file_share.usecase.FetchPcFileShareServerRunningUseCase
import com.kintmin.domain.file_share.usecase.StartPcFileShareServerUseCase
import com.kintmin.domain.file_share.usecase.StopPcFileShareServerUseCase
import com.kintmin.domain.karaoke.usecase.*
import com.kintmin.domain.karaoke_pitch.usecase.AnalyzeKaraokePitchUseCase
import com.kintmin.domain.karaoke_pitch.usecase.GetKaraokePitchStatusUseCase
import com.kintmin.domain.karaoke_pitch.usecase.SaveKaraokePitchNotesUseCase
import com.kintmin.domain.karaoke_pitch.usecase.SegmentPitchNotesUseCase
import com.kintmin.domain.listening_mode.usecase.EndListeningModeSessionUseCase
import com.kintmin.domain.listening_mode.usecase.ReportAbnormalListeningModeExitUseCase
import com.kintmin.domain.listening_mode.usecase.StartListeningModeSessionUseCase
import com.kintmin.domain.listening_stats.usecase.GetListenedAudioMediaListUseCase
import com.kintmin.domain.listening_stats.usecase.GetMyMusicOverviewUseCase
import com.kintmin.domain.listening_stats.usecase.GetYearInListeningUseCase
import com.kintmin.domain.lyrics.usecase.*
import com.kintmin.domain.playlist.usecase.*
import com.kintmin.domain.playlist_download.usecase.DownloadYoutubePlaylistUseCase
import com.kintmin.domain.playlist_download.usecase.PreviewPlaylistDownloadUseCase
import com.kintmin.domain.secret_mode.usecase.EndSecretModeUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretAudioMediaIdListFlowUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeEnabledFlowUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeMinutesFlowUseCase
import com.kintmin.domain.secret_mode.usecase.IsSecretAudioMediaUseCase
import com.kintmin.domain.secret_mode.usecase.StartSecretModeUseCase
import com.kintmin.domain.secret_mode.usecase.UpdateSecretModeMinutesUseCase
import com.kintmin.domain.step.usecase.*
import com.kintmin.domain.thumbnail_edit.usecase.*
import com.kintmin.domain.user.usecase.FetchUserIdUseCase
import com.kintmin.domain.user.usecase.RegisterUserUseCase
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val domainModule: Module = module {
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
