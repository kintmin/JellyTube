package com.kintmin.ios.notification

import com.kintmin.presentation.port.background_work.WorkResultNotice
import platform.Foundation.NSUUID
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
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

    /** 알림을 띄울 수 없으면 [fallback] 으로 넘긴다. 권한이 없어도 요청은 오류 없이 버려져 결과로는 알 수 없다. */
    fun show(notice: WorkResultNotice, fallback: (WorkResultNotice) -> Unit) {
        UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { settings ->
            val status = settings?.authorizationStatus
            if (status == UNAuthorizationStatusAuthorized || status == UNAuthorizationStatusProvisional) {
                show(notice)
            } else {
                fallback(notice)
            }
        }
    }

    fun contentOf(notice: WorkResultNotice) = UNMutableNotificationContent().apply {
        setTitle(notice.title)
        setBody(notice.body)
        notice.deepLink?.let { deepLink ->
            setUserInfo(mapOf(DEEP_LINK_KEY to deepLink))
        }
    }
}
