package com.kintmin.ios.di

import com.kintmin.domain.pc_share.port.ReceiveKeepAlive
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
import com.kintmin.presentation.platform.IosRainEffectViewFactory
import com.kintmin.presentation.port.AudioPreviewPlayer
import com.kintmin.presentation.port.BulkDownloadKeepAlive
import com.kintmin.presentation.port.DataMigrationSendController
import com.kintmin.presentation.port.FileShareServerController
import com.kintmin.presentation.port.KaraokePlayer
import com.kintmin.presentation.port.MigrationReceiveKeepAlive
import com.kintmin.presentation.port.MigrationSourceDiscovery
import com.kintmin.presentation.port.PlaybackController
import com.kintmin.presentation.port.RunningTaskMonitor
import com.kintmin.presentation.port.StartAnomalyDataCheck
import com.kintmin.presentation.port.StartAudioEditSave
import com.kintmin.presentation.port.StartLyricsVariantCreation
import com.kintmin.presentation.port.StartYoutubeDownload
import com.kintmin.presentation.port.StepMeasurementController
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
    single<StepMeasurementController> { IosStepMeasurementController(get(), get(), get(), get(), get(AppScope)) }
    single<FileShareServerController> { IosFileShareServerController(get(), get(), get()) }
    single<ReceiveKeepAlive> { IosReceiveKeepAlive() }
    single { IosDownloadTargetStore() }
    single<StartYoutubeDownload> { IosStartYoutubeDownload(get(), get(), get(), get(), get(), get(AppScope)) }
    single<StartAnomalyDataCheck> { IosStartAnomalyDataCheck(get(), get(), get(AppScope)) }
    single<StartLyricsVariantCreation> { IosStartLyricsVariantCreation(get(), get(), get(AppScope)) }
    single<StartAudioEditSave> { IosStartAudioEditSave(get(), get(), get(), get(), get(AppScope)) }
    single<MigrationReceiveKeepAlive> { IosMigrationReceiveKeepAlive() }
    single<BulkDownloadKeepAlive> { IosBulkDownloadKeepAlive() }
    single<DataMigrationSendController> { IosDataMigrationSendController(get(), get(), get()) }
    single<RunningTaskMonitor> { IosRunningTaskMonitor(get(), get()) }
    single<IosRainEffectViewFactory> { IosRainEffectViewAdapter(rainEffectBridge) }
}
