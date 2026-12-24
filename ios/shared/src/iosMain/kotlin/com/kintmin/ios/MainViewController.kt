package com.kintmin.ios

import com.kintmin.domain.edition.rule.EditionFeatures
import androidx.compose.ui.window.ComposeUIViewController
import com.kintmin.data.bridge.IosYoutubeTransferBridge
import com.kintmin.domain.step_count.usecase.FetchIsStepEnabledFlowUseCase
import com.kintmin.domain.user.usecase.RegisterUserUseCase
import com.kintmin.ios.notification.localNotificationDeepLinkOf
import com.kintmin.ios.storage.IosDownloadTargetStore
import com.kintmin.ios.storage.excludeAppDataFromIcloudBackup
import com.kintmin.ios.window.AppPreviewCover
import com.kintmin.presentation.di.AppScope
import com.kintmin.presentation.AppIntent
import com.kintmin.presentation.AppViewModel
import com.kintmin.presentation.JellyTubeApp
import com.kintmin.presentation.platform.screen.IosLandscapeLock
import com.kintmin.presentation.port.background_work.StartYoutubeDownload
import com.kintmin.presentation.port.sensor.StepMeasurementController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import platform.UIKit.UIViewController

/** Compose 밖(`onOpenURL`)에서 온 이벤트를 화면과 같은 인스턴스로 넘겨야 해서 한 벌만 둔다. */
private val appViewModel: AppViewModel by lazy { KoinPlatform.getKoin().get() }

private val appScope: CoroutineScope by lazy { KoinPlatform.getKoin().get(AppScope) }

private val appPreviewCover by lazy { AppPreviewCover(appViewModel.mustHideAppPreview, appViewModel.mustLeaveSecretScreens, appScope) }

/** Koin 초기화 직후 한 번 부른다. */
fun startApp() {
    excludeAppDataFromIcloudBackup(KoinPlatform.getKoin().get())
    appScope.launch { KoinPlatform.getKoin().get<RegisterUserUseCase>()() }
    appViewModel.sendIntent(AppIntent.InitializeMediaController)
    appPreviewCover.observeAppState()
    if (EditionFeatures.STEP_COUNT) restoreStepMeasurementIfEnabled()
    if (EditionFeatures.YOUTUBE) {
        KoinPlatform.getKoin().get<IosDownloadTargetStore>().migrate()
        resumeFinishedDownloads()
    }
}

/** 앱이 내려가 있는 사이에 끝난 전송은 받아 줄 코루틴이 없다. 같은 주소를 다시 태워 등록까지 잇는다. */
private fun resumeFinishedDownloads() {
    appScope.launch {
        val koin = KoinPlatform.getKoin()
        val finishedUrls = koin.get<IosYoutubeTransferBridge>().takeFinishedDownloadUrls()
        if (finishedUrls.isEmpty()) return@launch

        val execute = koin.get<StartYoutubeDownload>()
        val downloadTargetStore = koin.get<IosDownloadTargetStore>()
        finishedUrls.forEach { url ->
            val playlistId = downloadTargetStore.get(url) ?: return@forEach
            execute(url, playlistId)
        }
    }
}

/** iOS 는 상시 실행이 없어 앱이 뜰 때마다 다시 건다. 꺼져 있던 구간은 컨트롤러가 메운다. */
private fun restoreStepMeasurementIfEnabled() {
    appScope.launch {
        val koin = KoinPlatform.getKoin()
        if (koin.get<FetchIsStepEnabledFlowUseCase>()().first()) {
            koin.get<StepMeasurementController>().start()
        }
    }
}

fun mainViewController(): UIViewController = ComposeUIViewController {
    JellyTubeApp(
        navigationEventFlow = appViewModel.eventFlow,
        mustLeaveSecretScreens = appViewModel.mustLeaveSecretScreens,
        onSecretScreensLeft = { appViewModel.sendIntent(AppIntent.OnSecretScreensLeft) },
        onDeepLink = { url -> appViewModel.sendIntent(AppIntent.HandleDeepLink(url)) },
        onAppBackground = { appViewModel.sendIntent(AppIntent.OnAppBackground) },
    )
}

/** SwiftUI 의 `onOpenURL` 이 넘겨준다. */
fun handleDeepLink(url: String) {
    appViewModel.sendIntent(AppIntent.HandleDeepLink(url))
}

fun handleNotificationTap(userInfo: Map<Any?, *>) {
    val deepLink = localNotificationDeepLinkOf(userInfo) ?: return
    appViewModel.sendIntent(AppIntent.HandleDeepLink(deepLink))
}

/** 다른 앱이 "JellyTube 로 열기"로 넘긴 `file://` 주소. */
fun handleSharedAudioFile(url: String) {
    appViewModel.sendIntent(AppIntent.ImportSharedAudio(listOf(url)))
}

/** 앱 델리게이트가 허용 방향을 물을 때 읽는다. 감상모드에 있는 동안 가로만 허용한다. */
fun isLandscapeLocked(): Boolean = IosLandscapeLock.isLocked
