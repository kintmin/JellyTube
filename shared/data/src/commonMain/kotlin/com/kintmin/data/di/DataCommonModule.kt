package com.kintmin.data.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.kintmin.data.device.appInstallerExtension
import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.DatastoreUtilImpl
import com.kintmin.data.local_db.dao_facade.AudioMediaFacade
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.remote.sentry.SentryAppLog
import com.kintmin.data.remote.HttpDataSource
import com.kintmin.data.remote.HttpDataSourceImpl
import com.kintmin.data.remote.createHttpClient
import com.kintmin.data.remote.app_update.AppUpdateDataSource
import com.kintmin.data.remote.github.GitHubAppUpdateDataSource
import com.kintmin.data.remote.github.GitHubReleaseDataSourceImpl
import com.kintmin.data.remote.manana.KaraokeDataSource
import com.kintmin.data.remote.manana.KaraokeDataSourceImpl
import com.kintmin.data.remote.manana.UnavailableKaraokeDataSource
import com.kintmin.data.remote.lrclib.LyricsDataSource
import com.kintmin.data.remote.lrclib.LyricsDataSourceImpl
import com.kintmin.data.remote.youtube.extract.YoutubePlayerDataSource
import com.kintmin.data.remote.youtube.extract.YoutubePlayerDataSourceImpl
import com.kintmin.data.remote.youtube.extract.YoutubePlaylistDataSource
import com.kintmin.data.remote.youtube.extract.YoutubePlaylistDataSourceImpl
import com.kintmin.data.remote.youtube.transfer.InProcessAudioTransfer
import com.kintmin.data.remote.youtube.transfer.InProcessYoutubeAudioDownloader
import com.kintmin.data.remote.youtube.transfer.UnavailableYoutubeAudioDownloader
import com.kintmin.data.remote.youtube.transfer.YoutubeAudioDownloader
import com.kintmin.data.repository_impl.*
import com.kintmin.domain.app_log.repository.AppLogRepository
import com.kintmin.domain.app_update.repository.AppUpdateRepository
import com.kintmin.domain.audio_edit.repository.AudioEditRepository
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.chord_studio.repository.ChordStudioRepository
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import com.kintmin.domain.device.repository.DeviceStatusRepository
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.domain.ear_training.repository.CustomPracticeRepository
import com.kintmin.domain.ear_training.repository.EarnedBadgeRepository
import com.kintmin.domain.ear_training.repository.PassedTrainingRepository
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.karaoke_number.repository.KaraokeNumberRepository
import com.kintmin.domain.karaoke_pitch.repository.KaraokePitchRepository
import com.kintmin.domain.listen_history.repository.ListenHistoryRepository
import com.kintmin.domain.listening_mode.repository.ListeningModeRepository
import com.kintmin.domain.lyrics.repository.LyricsRepository
import com.kintmin.domain.lyrics.repository.LyricsTranslationRepository
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import com.kintmin.domain.playback.repository.PlaybackRepository
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import com.kintmin.domain.step_count.repository.StepRepository
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository
import com.kintmin.domain.user.repository.UserRepository
import com.kintmin.domain.youtube.repository.YoutubeRepository
import com.kintmin.log.AppLog
import io.ktor.client.HttpClient
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val dataCommonModule: Module = module {
    single<HttpClient> { createHttpClient() }
    single<HttpDataSource> { HttpDataSourceImpl(get()) }
    single<LyricsDataSource> { LyricsDataSourceImpl(get()) }
    // 출시 버전이 덜어낸 기능은 등록부터 상수 분기에 넣어야 R8 가 구현까지 지운다.
    if (EditionFeatures.KARAOKE_NUMBER_SEARCH) {
        single<KaraokeDataSource> { KaraokeDataSourceImpl(get()) }
    } else {
        single<KaraokeDataSource> { UnavailableKaraokeDataSource }
    }
    if (EditionFeatures.APP_UPDATE_FROM_GITHUB) {
        single<AppUpdateDataSource> { GitHubAppUpdateDataSource(GitHubReleaseDataSourceImpl(get()), appInstallerExtension) }
    }
    if (EditionFeatures.YOUTUBE) {
        single<YoutubePlayerDataSource> { YoutubePlayerDataSourceImpl(get()) }
        single<YoutubePlaylistDataSource> { YoutubePlaylistDataSourceImpl(get()) }
        single { InProcessAudioTransfer(get()) }
        single { InProcessYoutubeAudioDownloader(get(), get(), get()) }
        singleOf(::YoutubeRepositoryImpl) bind YoutubeRepository::class
    } else {
        single<YoutubeAudioDownloader> { UnavailableYoutubeAudioDownloader }
    }
    single<DatastoreUtil> { DatastoreUtilImpl(get<DataStore<Preferences>>()) }

    single { get<JellyTubeDatabase>().audioMediaDao() }
    single { get<JellyTubeDatabase>().playlistDao() }
    single { get<JellyTubeDatabase>().playlistTrackDao() }
    single { get<JellyTubeDatabase>().stepDao() }
    single { get<JellyTubeDatabase>().listenEventDao() }
    single { get<JellyTubeDatabase>().audioEditProjectDao() }
    single { get<JellyTubeDatabase>().karaokePitchDao() }
    single { get<JellyTubeDatabase>().melodyProjectDao() }
    single { get<JellyTubeDatabase>().earTrainingRecordDao() }
    single { get<JellyTubeDatabase>().customPracticeDao() }
    single { get<JellyTubeDatabase>().thumbnailEditProjectDao() }
    singleOf(::AudioMediaFacade)

    singleOf(::AnsweredQuestionRepositoryImpl) bind AnsweredQuestionRepository::class
    singleOf(::AppLogRepositoryImpl) bind AppLogRepository::class
    singleOf(::SentryAppLog) bind AppLog::class
    single<ListeningModeRepository> { ListeningModeRepositoryImpl(get(), get()) }
    singleOf(::AudioEditRepositoryImpl) bind AudioEditRepository::class
    singleOf(::AudioMediaRepositoryImpl) bind AudioMediaRepository::class
    singleOf(::PassedTrainingRepositoryImpl) bind PassedTrainingRepository::class
    singleOf(::PlaybackRepositoryImpl) bind PlaybackRepository::class
    singleOf(::AudioTrackRepositoryImpl) bind AudioTrackRepository::class
    singleOf(::BackupRepositoryImpl) bind BackupRepository::class
    singleOf(::CustomPracticeRepositoryImpl) bind CustomPracticeRepository::class
    singleOf(::DataMigrationRepositoryImpl) bind DataMigrationRepository::class
    singleOf(::DeviceStatusRepositoryImpl) bind DeviceStatusRepository::class
    singleOf(::EarnedBadgeRepositoryImpl) bind EarnedBadgeRepository::class
    singleOf(::ListenHistoryRepositoryImpl) bind ListenHistoryRepository::class
    singleOf(::LyricsRepositoryImpl) bind LyricsRepository::class
    singleOf(::LyricsTranslationRepositoryImpl) bind LyricsTranslationRepository::class
    singleOf(::KaraokeNumberRepositoryImpl) bind KaraokeNumberRepository::class
    single<KaraokePitchRepository> { KaraokePitchRepositoryImpl(client = get(), estimator = get(), karaokePitchDao = get()) }
    singleOf(::ChordStudioRepositoryImpl) bind ChordStudioRepository::class
    singleOf(::MelodyProjectRepositoryImpl) bind MelodyProjectRepository::class
    singleOf(::AppUpdateRepositoryImpl) bind AppUpdateRepository::class
    singleOf(::PlaylistRepositoryImpl) bind PlaylistRepository::class
    singleOf(::SecretModeRepositoryImpl) bind SecretModeRepository::class
    singleOf(::StepRepositoryImpl) bind StepRepository::class
    singleOf(::ThumbnailEditRepositoryImpl) bind ThumbnailEditRepository::class
    singleOf(::UserRepositoryImpl) bind UserRepository::class
}
