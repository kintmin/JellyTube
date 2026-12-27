package com.kintmin.jellytube.di

import com.kintmin.presentation.port.sensor.UnavailableStepMeasurementController
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.pc_file_share.port.ReceiveKeepAlive
import com.kintmin.domain.step_count.port.ScheduleDailyStepClosing
import com.kintmin.jellytube.adapter.exoplayer.AudioPreviewPlayerImpl
import com.kintmin.jellytube.adapter.audio_track.MelodyPlayerImpl
import com.kintmin.jellytube.adapter.exoplayer.KaraokePlayerImpl
import com.kintmin.jellytube.adapter.nsd.NsdMigrationSourceDiscovery
import com.kintmin.jellytube.adapter.service.BulkDownloadKeepAliveImpl
import com.kintmin.jellytube.adapter.service.DataMigrationSendControllerImpl
import com.kintmin.jellytube.adapter.service.FileShareServerControllerImpl
import com.kintmin.jellytube.adapter.service.MigrationReceiveKeepAliveImpl
import com.kintmin.jellytube.adapter.service.PlaybackControllerImpl
import com.kintmin.jellytube.adapter.service.ReceiveKeepAliveImpl
import com.kintmin.jellytube.adapter.service.StepMeasurementControllerImpl
import com.kintmin.jellytube.adapter.worker.RunningTaskMonitorImpl
import com.kintmin.jellytube.adapter.worker.ScheduleDailyStepClosingImpl
import com.kintmin.jellytube.adapter.worker.StartAnomalyDataCheckImpl
import com.kintmin.jellytube.adapter.worker.StartAudioEditSaveImpl
import com.kintmin.jellytube.adapter.worker.StartMelodySaveImpl
import com.kintmin.jellytube.adapter.worker.StartLyricsVariantCreationImpl
import com.kintmin.jellytube.adapter.worker.StartYoutubeDownloadImpl
import com.kintmin.jellytube.push_notification.PushNotificationManager
import com.kintmin.jellytube.push_notification.PushNotificationManagerImpl
import com.kintmin.presentation.port.playback.AudioPreviewPlayer
import com.kintmin.presentation.port.background_work.BulkDownloadKeepAlive
import com.kintmin.presentation.port.local_network.DataMigrationSendController
import com.kintmin.presentation.port.local_network.FileShareServerController
import com.kintmin.presentation.port.playback.KaraokePlayer
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.background_work.MigrationReceiveKeepAlive
import com.kintmin.presentation.port.local_network.MigrationSourceDiscovery
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.background_work.RunningTaskMonitor
import com.kintmin.presentation.port.background_work.StartAnomalyDataCheck
import com.kintmin.presentation.port.background_work.StartAudioEditSave
import com.kintmin.presentation.port.background_work.StartMelodySave
import com.kintmin.presentation.port.background_work.StartLyricsVariantCreation
import com.kintmin.presentation.port.background_work.StartYoutubeDownload
import com.kintmin.presentation.port.sensor.StepMeasurementController
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Worker 바인딩만 [workerModule] 로 나눠 둔다. `workerOf` 는 `workManagerFactory()` 가 쓰는
 * 별도 해석 경로라 `single` 과 성격이 다르다.
 */
val appModule: Module = module {

    single<PushNotificationManager> { PushNotificationManagerImpl(androidContext(), get()) }
    single<PlaybackController> { PlaybackControllerImpl(androidContext(), get()) }
    single<AudioPreviewPlayer> { AudioPreviewPlayerImpl(androidContext()) }
    factory<KaraokePlayer> { KaraokePlayerImpl(androidContext()) }
    factory<MelodyPlayer> { MelodyPlayerImpl() }
    if (EditionFeatures.STEP_COUNT) {
        single<StepMeasurementController> { StepMeasurementControllerImpl(androidContext()) }
    } else {
        single<StepMeasurementController> { UnavailableStepMeasurementController }
    }
    single<FileShareServerController> { FileShareServerControllerImpl(androidContext(), get(), get(), get(), get()) }
    single<ScheduleDailyStepClosing> { ScheduleDailyStepClosingImpl(androidContext()) }
    if (EditionFeatures.YOUTUBE) {
        single<StartYoutubeDownload> { StartYoutubeDownloadImpl(androidContext()) }
    }
    single<StartAnomalyDataCheck> { StartAnomalyDataCheckImpl(androidContext()) }
    single<StartLyricsVariantCreation> { StartLyricsVariantCreationImpl(androidContext()) }
    single<StartAudioEditSave> { StartAudioEditSaveImpl(androidContext()) }
    single<StartMelodySave> { StartMelodySaveImpl(androidContext()) }
    single<MigrationSourceDiscovery> { NsdMigrationSourceDiscovery(androidContext(), get()) }
    single<MigrationReceiveKeepAlive> { MigrationReceiveKeepAliveImpl(androidContext()) }
    single<ReceiveKeepAlive> { ReceiveKeepAliveImpl }
    single { BulkDownloadKeepAliveImpl(androidContext()) }
    single<BulkDownloadKeepAlive> { get<BulkDownloadKeepAliveImpl>() }
    single<DataMigrationSendController> { DataMigrationSendControllerImpl(androidContext(), get(), get(), get()) }
    single<RunningTaskMonitor> { RunningTaskMonitorImpl(androidContext(), get(), get(), get(), get()) }
}
