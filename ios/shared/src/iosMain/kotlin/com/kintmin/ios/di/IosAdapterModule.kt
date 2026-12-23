package com.kintmin.ios.di

import com.kintmin.presentation.port.sensor.UnavailableStepMeasurementController
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.pc_file_share.port.ReceiveKeepAlive
import com.kintmin.ios.adapter.avfaudio.IosAudioPreviewPlayer
import com.kintmin.ios.adapter.coremotion.IosStepMeasurementController
import com.kintmin.ios.adapter.in_process.IosBulkDownloadKeepAlive
import com.kintmin.ios.adapter.in_process.IosDataMigrationSendController
import com.kintmin.ios.adapter.in_process.IosFileShareServerController
import com.kintmin.ios.adapter.in_process.IosMigrationReceiveKeepAlive
import com.kintmin.ios.adapter.in_process.IosReceiveKeepAlive
import com.kintmin.ios.adapter.in_process.IosRunningTaskMonitor
import com.kintmin.ios.adapter.in_process.IosStartAnomalyDataCheck
import com.kintmin.ios.adapter.in_process.IosStartAudioEditSave
import com.kintmin.ios.adapter.in_process.IosStartLyricsVariantCreation
import com.kintmin.ios.adapter.in_process.IosStartYoutubeDownload
import com.kintmin.ios.adapter.avfaudio.IosMelodyPlayer
import com.kintmin.ios.adapter.in_process.IosStartMelodySave
import com.kintmin.ios.adapter.swift.IosKaraokePlayer
import com.kintmin.ios.adapter.swift.IosMigrationSourceDiscovery
import com.kintmin.ios.adapter.swift.IosPlaybackController
import com.kintmin.ios.adapter.swift.IosRainEffectViewAdapter
import com.kintmin.ios.bridge.IosKaraokePlayerBridge
import com.kintmin.ios.bridge.IosMediaControllerBridge
import com.kintmin.ios.bridge.IosMigrationSourceBrowserBridge
import com.kintmin.ios.bridge.IosRainEffectBridge
import com.kintmin.ios.storage.IosDownloadTargetStore
import com.kintmin.presentation.di.AppScope
import com.kintmin.presentation.platform.effect.IosRainEffectViewFactory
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
import org.koin.core.module.Module
import org.koin.dsl.module

/** Swift 가 구현한 브릿지를 생성자에 넘겨야 해서 `val` 이 아니라 함수다. */
internal fun iosAdapterModule(
    mediaControllerBridge: IosMediaControllerBridge,
    migrationSourceBrowserBridge: IosMigrationSourceBrowserBridge,
    rainEffectBridge: IosRainEffectBridge,
    karaokePlayerBridge: IosKaraokePlayerBridge,
): Module = module {
    single<PlaybackController> { IosPlaybackController(mediaControllerBridge) }
    single<MigrationSourceDiscovery> { IosMigrationSourceDiscovery(migrationSourceBrowserBridge) }
    single<AudioPreviewPlayer> { IosAudioPreviewPlayer() }
    factory<KaraokePlayer> { IosKaraokePlayer(karaokePlayerBridge) }
    factory<MelodyPlayer> { IosMelodyPlayer() }
    if (EditionFeatures.STEP_COUNT) {
        single<StepMeasurementController> { IosStepMeasurementController(get(), get(), get(), get(), get(AppScope)) }
    } else {
        single<StepMeasurementController> { UnavailableStepMeasurementController }
    }
    single<FileShareServerController> { IosFileShareServerController(get(), get(), get()) }
    single<ReceiveKeepAlive> { IosReceiveKeepAlive() }
    if (EditionFeatures.YOUTUBE) {
        single { IosDownloadTargetStore() }
        single<StartYoutubeDownload> { IosStartYoutubeDownload(get(), get(), get(), get(), get(), get(), get(AppScope)) }
    }
    single<StartAnomalyDataCheck> { IosStartAnomalyDataCheck(get(), get(), get(), get(AppScope)) }
    single<StartLyricsVariantCreation> { IosStartLyricsVariantCreation(get(), get(), get(), get(AppScope)) }
    single<StartAudioEditSave> { IosStartAudioEditSave(get(), get(), get(), get(), get(), get(AppScope)) }
    single<StartMelodySave> { IosStartMelodySave(get(), get(), get(), get(), get(AppScope)) }
    single<MigrationReceiveKeepAlive> { IosMigrationReceiveKeepAlive() }
    single<BulkDownloadKeepAlive> { IosBulkDownloadKeepAlive() }
    single<DataMigrationSendController> { IosDataMigrationSendController(get(), get(), get()) }
    single<RunningTaskMonitor> { IosRunningTaskMonitor(get(), get(), get()) }
    single<IosRainEffectViewFactory> { IosRainEffectViewAdapter(rainEffectBridge) }
}
