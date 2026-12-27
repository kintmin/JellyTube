package com.kintmin.ios.window

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIColor
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowLevelAlert
import platform.UIKit.UIWindowScene
import platform.UIKit.colorNamed

/** 앱 전환 화면에 비밀 화면이 보이지 않게 덮는다. 다이얼로그와 네이티브 뷰까지 덮어야 해서 별도 창이다. */
internal class AppPreviewCover(
    private val mustHide: StateFlow<Boolean>,
    private val mustLeaveSecretScreens: StateFlow<Boolean>,
    private val scope: CoroutineScope,
) {
    private var window: UIWindow? = null
    private var uncoverJob: Job? = null

    fun observeAppState() {
        // 앱 전환 화면만 띄우면 백그라운드 알림이 오지 않고, 비활성 알림은 빠질 수 있어 둘 다 받는다.
        observe(UIApplicationWillResignActiveNotification, ::cover)
        observe(UIApplicationDidEnterBackgroundNotification, ::cover)
        observe(UIApplicationDidBecomeActiveNotification, ::uncover)
    }

    private fun observe(name: String?, action: () -> Unit) {
        NSNotificationCenter.defaultCenter.addObserverForName(name, `object` = null, queue = null) { action() }
    }

    private fun cover() {
        uncoverJob?.cancel()
        if (window != null || !mustHide.value) return
        val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull() as? UIWindowScene ?: return
        window = UIWindow(windowScene = scene).apply {
            rootViewController = UIViewController().apply { view.backgroundColor = UIColor.colorNamed("LaunchBackground") }
            windowLevel = UIWindowLevelAlert + 1
            hidden = false
        }
    }

    private fun uncover() {
        uncoverJob?.cancel()
        uncoverJob = scope.launch {
            mustLeaveSecretScreens.first { !it }
            window?.hidden = true
            window = null
        }
    }
}
