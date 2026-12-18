package com.kintmin.ios.notification

import com.kintmin.presentation.platform.continueInBackgroundWhile
import com.kintmin.presentation.platform.device.fetchCanShowNotifications
import com.kintmin.presentation.port.background_work.WorkResultNotice
import platform.Foundation.NSUUID
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

private const val DEEP_LINK_KEY = "deepLink"

internal fun localNotificationDeepLinkOf(userInfo: Map<Any?, *>): String? = userInfo[DEEP_LINK_KEY] as? String

/** 작업이 끝났을 때 한 번 띄우는 로컬 알림. 권한이 없으면 시스템이 조용히 버린다. */
internal object IosLocalNotification {

    fun show(notice: WorkResultNotice) {
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = NSUUID().UUIDString,
            content = contentOf(notice),
            trigger = null,
        )
        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(request, withCompletionHandler = null)
    }

    /**
     * 알림을 띄울 수 없으면 [fallback] 으로 넘긴다. 권한이 없어도 요청은 오류 없이 버려져 결과로는 알 수 없다.
     * 설정 조회는 비동기라 유예 안에서 기다린다 — 밖에서 기다리면 서스펜드된 동안 멈춰 돌아와서야 알린다.
     */
    suspend fun show(notice: WorkResultNotice, fallback: (WorkResultNotice) -> Unit) {
        if (continueInBackgroundWhile { fetchCanShowNotifications() }) show(notice) else fallback(notice)
    }

    fun contentOf(notice: WorkResultNotice) = UNMutableNotificationContent().apply {
        setTitle(notice.title)
        setBody(notice.body)
        notice.deepLink?.let { deepLink ->
            setUserInfo(mapOf(DEEP_LINK_KEY to deepLink))
        }
    }
}
