package com.kintmin.jellytube.intent

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.kintmin.jellytube.MainActivity
import com.kintmin.presentation.deeplink.DeepLinkConstants

internal fun Context.mediaSessionPendingIntent() = deepLinkPendingIntent(
    IntentRequestCode.MEDIA_SESSION_NOTIFICATION,
    DeepLinkConstants.UrlBuilder.playerScreen(DeepLinkConstants.PlayerScreenEntry.Playlist),
)

internal fun Context.stepScreenPendingIntent() = deepLinkPendingIntent(
    IntentRequestCode.SENSOR_STEP_NOTIFICATION,
    DeepLinkConstants.UrlBuilder.stepScreen(),
)

/** 갈 화면이 없는 알림도 탭하면 앱은 연다. 탭해도 반응이 없으면 멈춘 것처럼 보인다. */
internal fun Context.workResultPendingIntent(
    requestCode: Int,
    deepLink: String?,
): PendingIntent {
    if (deepLink == null) return bringAppToFrontPendingIntent()
    return deepLinkPendingIntent(requestCode, deepLink)
}

/** 딥링크는 화면 스택을 비워 떠 있던 보내기 화면과 이전 세션을 닫는다. 앱을 앞으로 가져오기만 한다. */
internal fun Context.bringAppToFrontPendingIntent() = mainActivityPendingIntent(
    IntentRequestCode.BRING_APP_TO_FRONT,
    Intent(this, MainActivity::class.java)
        .setAction(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER),
)

private fun Context.deepLinkPendingIntent(requestCode: Int, deepLink: String) = mainActivityPendingIntent(
    requestCode,
    Intent(this, MainActivity::class.java)
        .setAction(Intent.ACTION_VIEW)
        .setData(deepLink.toUri()),
)

private fun Context.mainActivityPendingIntent(requestCode: Int, intent: Intent): PendingIntent =
    PendingIntent.getActivity(
        this,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
