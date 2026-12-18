package com.kintmin.jellytube.push_notification

import com.kintmin.jellytube.push_notification.notifications.PushNotification
import com.kintmin.jellytube.push_notification.notifications.WorkResultPushNotification

interface PushNotificationManager {

    fun sendNotification(notificationData: PushNotification): Result<Unit>

    /** 알림을 띄울 수 없으면 앱 안의 토스트로 돌린다. */
    fun sendWorkResult(notificationData: WorkResultPushNotification)
    fun cancelNotification(id: Int): Result<Unit>
}