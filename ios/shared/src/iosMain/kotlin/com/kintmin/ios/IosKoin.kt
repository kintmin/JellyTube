package com.kintmin.ios

import com.kintmin.data.bridge.IosLyricsTranslatorBridge
import com.kintmin.data.bridge.IosPitchEstimatorBridge
import com.kintmin.data.bridge.IosYoutubeTransferBridge
import com.kintmin.data.di.dataCommonModule
import com.kintmin.domain.di.domainModule
import com.kintmin.data.di.dataIosModule
import com.kintmin.data.remote.sentry.initSentry
import com.kintmin.ios.bridge.IosKaraokePlayerBridge
import com.kintmin.ios.bridge.IosMediaControllerBridge
import com.kintmin.ios.bridge.IosMigrationSourceBrowserBridge
import com.kintmin.ios.bridge.IosRainEffectBridge
import com.kintmin.ios.di.iosAdapterModule
import com.kintmin.presentation.di.presentationModule
import org.koin.core.context.startKoin
import platform.Foundation.NSBundle
import kotlin.experimental.ExperimentalNativeApi

/**
 * Swift 가 `IosKoinKt.doInitIosKoin(...)` 으로 부른다.
 * 파일명이 Obj-C 클래스명을 정하므로 이 파일 이름을 바꾸면 Swift 호출부가 깨진다.
 */
@OptIn(ExperimentalNativeApi::class)
fun initIosKoin(
    youtubeTransferBridge: IosYoutubeTransferBridge,
    lyricsTranslatorBridge: IosLyricsTranslatorBridge,
    mediaControllerBridge: IosMediaControllerBridge,
    migrationSourceBrowserBridge: IosMigrationSourceBrowserBridge,
    rainEffectBridge: IosRainEffectBridge,
    pitchEstimatorBridge: IosPitchEstimatorBridge,
    karaokePlayerBridge: IosKaraokePlayerBridge,
) {
    val bundle = NSBundle.mainBundle
    val version = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString")
    val build = bundle.objectForInfoDictionaryKey("CFBundleVersion")
    initSentry(
        isDebug = Platform.isDebugBinary,
        release = "${bundle.bundleIdentifier}@$version+$build",
    )
    startKoin {
        modules(
            dataCommonModule,
            domainModule,
            dataIosModule(youtubeTransferBridge, lyricsTranslatorBridge, pitchEstimatorBridge),
            presentationModule,
            iosAdapterModule(mediaControllerBridge, migrationSourceBrowserBridge, rainEffectBridge, karaokePlayerBridge),
        )
    }
}
