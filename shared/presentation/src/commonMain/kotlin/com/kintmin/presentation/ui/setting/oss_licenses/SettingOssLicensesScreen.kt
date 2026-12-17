package com.kintmin.presentation.ui.setting.oss_licenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.platform.PlatformWebView
import com.kintmin.presentation.platform.rememberWebViewHandle

private const val OSS_LICENSES_URL = "https://kintmin.github.io/jellytube-releases/LICENSES.html"

@Composable
fun SettingOssLicensesScreen(
    navigateToBack: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = "오픈소스 라이선스",
                onClickBack = navigateToBack,
            )
        },
    ) { innerPadding ->
        val modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        if (LocalInspectionMode.current) {
            Box(modifier = modifier, contentAlignment = Alignment.Center) { Text("WebView Preview") }
        } else {
            OssLicensesWebView(modifier = modifier)
        }
    }
}

@Composable
private fun OssLicensesWebView(modifier: Modifier) {
    val handle = rememberWebViewHandle()
    val uriHandler = LocalUriHandler.current
    if (handle.isCreationFailed) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = "앱 안에서 열 수 없습니다.", textAlign = TextAlign.Center)
            Button(onClick = { uriHandler.openUri(OSS_LICENSES_URL) }) { Text("브라우저에서 열기") }
        }
        return
    }
    PlatformWebView(
        handle = handle,
        url = OSS_LICENSES_URL,
        onUrlChanged = {},
        onExternalSchemeFailed = {},
        modifier = modifier,
    )
    // 표의 라이브러리 링크를 따라갔다면 고지 페이지로 먼저 돌아온다.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = handle.canGoBack,
    ) {
        handle.goBack()
    }
}

@Preview
@Composable
private fun SettingOssLicensesScreenPreview() {
    JellyTubeTheme {
        SettingOssLicensesScreen(navigateToBack = {})
    }
}
