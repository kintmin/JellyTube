package com.kintmin.jellytube

import com.kintmin.domain.edition.rule.EditionFeatures
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.kintmin.jellytube.service.step.StepForegroundService
import com.kintmin.presentation.AppIntent
import com.kintmin.presentation.AppViewModel
import com.kintmin.presentation.JellyTubeApp
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

private const val SPLASH_FADE_MILLIS = 200L

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // API 30 이하에서는 리스너를 거는 순간 라이브러리가 스플래시 뷰를 직접 올리므로, 재생성 때 걸면 다시 보인다.
        if (savedInstanceState == null) {
            splashScreen.setOnExitAnimationListener { splash ->
                // API 31~32 에서는 이 콜백 직전에 라이브러리가 테마의 시스템 바 설정으로 되돌려 놓는다.
                applyEdgeToEdge()
                splash.view.animate()
                    .alpha(0f)
                    .setDuration(SPLASH_FADE_MILLIS)
                    .withEndAction { splash.remove() }
                    .start()
            }
        }

        viewModel.sendIntent(AppIntent.InitializeMediaController)
        handleIntent(intent)
        applyEdgeToEdge()
        // 앱이 내려갈 때 걸면 미리보기가 이미 찍힌 뒤일 수 있어 값이 바뀌는 즉시 건다.
        lifecycleScope.launch { viewModel.mustHideAppPreview.collect(::setAppPreviewHidden) }

        setContent {
            JellyTubeApp(
                navigationEventFlow = viewModel.eventFlow,
                mustLeaveSecretScreens = viewModel.mustLeaveSecretScreens,
                onSecretScreensLeft = { viewModel.sendIntent(AppIntent.OnSecretScreensLeft) },
                onDeepLink = { url -> viewModel.sendIntent(AppIntent.HandleDeepLink(url)) },
                onAppBackground = { viewModel.sendIntent(AppIntent.OnAppBackground) },
            )
        }

        if (EditionFeatures.STEP_COUNT) StepForegroundService.startService(this)
    }

    private fun setAppPreviewHidden(isHidden: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!isHidden)
        } else if (isHidden) {
            // 미리보기만 막는 API 가 없는 버전이라 사용자의 스크린샷도 함께 막힌다.
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun applyEdgeToEdge() {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
        setIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return

        val uri = intent.data
        if (uri != null) {
            intent.data = null  // 사용된 딥링크는 소비
            viewModel.sendIntent(AppIntent.HandleDeepLink(uri.toString()))
            return
        }

        val sharedUris = when (intent.action) {
            Intent.ACTION_SEND -> listOfNotNull(intent.extraStream())
            Intent.ACTION_SEND_MULTIPLE -> intent.extraStreamList()
            else -> emptyList()
        }
        if (sharedUris.isNotEmpty()) {
            intent.removeExtra(Intent.EXTRA_STREAM)  // 재처리 방지
            viewModel.sendIntent(AppIntent.ImportSharedAudio(sharedUris.map { it.toString() }))
        }
    }

    @Suppress("DEPRECATION")
    private fun Intent.extraStream(): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            getParcelableExtra(Intent.EXTRA_STREAM)
        }

    @Suppress("DEPRECATION")
    private fun Intent.extraStreamList(): List<Uri> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            getParcelableArrayListExtra(Intent.EXTRA_STREAM)
        }.orEmpty()
}
