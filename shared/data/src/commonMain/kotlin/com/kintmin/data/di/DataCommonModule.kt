package com.kintmin.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.kintmin.data.device.appInstallerExtension
import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.DatastoreUtilImpl
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.log.SentryAppLog
import com.kintmin.data.remote.HttpDataSource
import com.kintmin.data.remote.HttpDataSourceImpl
import com.kintmin.data.remote.createHttpClient
import com.kintmin.data.remote.github.GitHubReleaseDataSource
import com.kintmin.data.remote.github.GitHubReleaseDataSourceImpl
import com.kintmin.data.remote.karaoke.KaraokeDataSource
import com.kintmin.data.remote.karaoke.KaraokeDataSourceImpl
import com.kintmin.data.remote.lyrics.LyricsDataSource
import com.kintmin.data.remote.lyrics.LyricsDataSourceImpl
import com.kintmin.data.remote.youtube.extract.YoutubePlayerDataSource
import com.kintmin.data.remote.youtube.extract.YoutubePlayerDataSourceImpl
import com.kintmin.data.remote.youtube.extract.YoutubePlaylistDataSource
import com.kintmin.data.remote.youtube.extract.YoutubePlaylistDataSourceImpl
import com.kintmin.data.remote.youtube.transfer.InProcessAudioTransfer
import com.kintmin.data.remote.youtube.transfer.InProcessYoutubeAudioDownloader
import com.kintmin.data.repository_impl.*
import com.kintmin.domain.app_log.repository.AppLogRepository
import com.kintmin.domain.app_setting.repository.AppSettingRepository
import com.kintmin.domain.app_update.repository.AppUpdateRepository
import com.kintmin.domain.audio_edit.repository.AudioEditRepository
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_play_setting.repository.AudioPlaySettingRepository
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.data_migration.repository.DataMigrationRepository
import com.kintmin.domain.device.repository.DeviceStatusRepository
import com.kintmin.domain.karaoke.repository.KaraokeRepository
import com.kintmin.domain.karaoke_pitch.repository.KaraokePitchRepository
import com.kintmin.domain.listening_mode.repository.ListeningModeSessionRepository
import com.kintmin.domain.listening_stats.repository.ListeningStatsRepository
import com.kintmin.domain.lyrics.repository.LyricsRepository
import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import com.kintmin.domain.step.repository.StepRepository
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository
import com.kintmin.domain.user.repository.UserRepository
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
}
