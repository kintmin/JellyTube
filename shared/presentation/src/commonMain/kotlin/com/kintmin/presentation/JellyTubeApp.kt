package com.kintmin.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.navigation.compose.rememberNavController
import com.kintmin.presentation.app_scope.NotificationNotice
import com.kintmin.presentation.app_scope.SecretModeRunner
import com.kintmin.presentation.app_scope.WorkResultToasts
import com.kintmin.presentation.component.dialog.NotificationNoticeDialog
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.navigation.MainNavHost
import com.kintmin.presentation.navigation.NavigationEvent
import com.kintmin.presentation.platform.PlatformToastHost
import com.kintmin.presentation.platform.device.AppPermission
import com.kintmin.presentation.platform.device.rememberPermissionController
import com.kintmin.presentation.platform.keepsReceivingInBackground
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.platform.screen.KeepScreenOnEffect
import com.kintmin.presentation.port.local_network.FileShareServerController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.koin.compose.koinInject

@Composable
fun JellyTubeApp(
    navigationEventFlow: Flow<NavigationEvent>,
    mustLeaveSecretScreens: StateFlow<Boolean>,
    onSecretScreensLeft: () -> Unit,
    onDeepLink: (url: String) -> Unit,
    onAppBackground: () -> Unit,
) {
    val navController = rememberNavController()

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { onAppBackground() }
    val secretModeRunner = koinInject<SecretModeRunner>()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { secretModeRunner.endIfExpired() }

    // 앱을 나가면 받기가 멈추는 플랫폼은, 서버가 켜진 동안 어느 화면에서든 자동 잠금으로 서스펜드되지 않게 한다.
    if (!keepsReceivingInBackground) {
        val isFileShareRunning by koinInject<FileShareServerController>().isRunning.collectAsState()
        KeepScreenOnEffect(enabled = isFileShareRunning)
    }

    JellyTubeTheme {
        Surface {
            Box(modifier = Modifier.fillMaxSize()) {
                MainNavHost(
                    navController = navController,
                    navigationEventFlow = navigationEventFlow,
                    mustLeaveSecretScreens = mustLeaveSecretScreens,
                    onSecretScreensLeft = onSecretScreensLeft,
                    onDeepLink = onDeepLink,
                )
                WorkResultNoticeHost()
                // 화면 위에 떠야 하므로 NavHost 뒤에 둔다. Android 에서는 no-op 이다.
                PlatformToastHost()
            }
        }
    }
}

/** 어느 화면에서 작업을 시작했든 알림을 묻고, 알림으로 못 보낸 결과를 띄우는 자리는 하나다. */
@Composable
private fun WorkResultNoticeHost() {
    val permissionController = rememberPermissionController()
    val notificationNotice = koinInject<NotificationNotice>()
    LaunchedEffect(Unit) {
        notificationNotice.askRequests.collect {
            // 묻는 것은 OS 권한 창이라 권한만 본다. 권한을 주고 표시만 꺼 둔 것은 사용자의 선택이다.
            notificationNotice.ask(permissionController.isGranted(AppPermission.Notification))
        }
    }

    val toaster = rememberToaster()
    val workResultToasts = koinInject<WorkResultToasts>()
    LifecycleStartEffect(Unit) {
        workResultToasts.onAppVisibilityChanged(true)
        onStopOrDispose { workResultToasts.onAppVisibilityChanged(false) }
    }
    LaunchedEffect(Unit) {
        workResultToasts.notices.collect { notice -> toaster.showLong("${notice.title}\n${notice.body}") }
    }

    val isNoticeVisible by notificationNotice.isVisible.collectAsState()
    NotificationNoticeDialog(
        showDialog = isNoticeVisible,
        onAllow = { permissionController.request(listOf(AppPermission.Notification)) },
        onDismiss = notificationNotice::close,
    )
}
