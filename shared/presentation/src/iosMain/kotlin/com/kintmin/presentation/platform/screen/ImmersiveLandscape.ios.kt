package com.kintmin.presentation.platform.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIInterfaceOrientationMaskAll
import platform.UIKit.UIInterfaceOrientationMaskLandscape
import platform.UIKit.UIWindowScene
import platform.UIKit.UIWindowSceneGeometryPreferencesIOS
import platform.UIKit.setNeedsUpdateOfSupportedInterfaceOrientations

/**
 * 방향 고정은 앱 델리게이트가 허용 방향을 물을 때 답하는 쪽이라 Swift 가 이 값을 읽는다.
 * Compose 화면 컨트롤러는 허용 방향을 고쳐 쓸 수 없다.
 */
object IosLandscapeLock {
    var isLocked: Boolean = false
        private set

    internal fun set(locked: Boolean) {
        isLocked = locked
        val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull() as? UIWindowScene ?: return
        scene.keyWindow?.rootViewController?.setNeedsUpdateOfSupportedInterfaceOrientations()
        // iPad 창 모드에서는 OS 가 이 요청을 무시한다.
        scene.requestGeometryUpdateWithPreferences(
            UIWindowSceneGeometryPreferencesIOS(
                interfaceOrientations = if (locked) UIInterfaceOrientationMaskLandscape else UIInterfaceOrientationMaskAll,
            ),
            errorHandler = null,
        )
    }
}

// iPhone 은 가로에서 상태 바를 스스로 숨긴다. 바를 따로 숨기지 않는다.
@Composable
actual fun ImmersiveLandscapeEffect() {
    DisposableEffect(Unit) {
        IosLandscapeLock.set(true)
        onDispose { IosLandscapeLock.set(false) }
    }
}
