package com.kintmin.jellytube.push_notification

import android.Manifest.permission
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kintmin.jellytube.push_notification.notifications.PushNotification
import com.kintmin.jellytube.push_notification.notifications.WorkResultPushNotification
import com.kintmin.presentation.app_scope.WorkResultToasts

class PushNotificationManagerImpl(
    private val appContext: Context,
    private val workResultToasts: WorkResultToasts,
): PushNotificationManager {

    override fun sendNotification(notificationData: PushNotification): Result<Unit> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(appContext, permission.POST_NOTIFICATIONS) != PERMISSION_GRANTED) {
                    throw SecurityException("POST_NOTIFICATIONS 권한이 없습니다.")
                }
            }
            // 12 이하에는 권한이 없어 앱 알림을 통째로 끈 것은 이것으로만 보인다. 꺼져 있어도 notify 는 조용히 버린다.
            if (!NotificationManagerCompat.from(appContext).areNotificationsEnabled()) {
                throw SecurityException("앱 알림이 꺼져 있습니다.")
            }

            val notification = notificationData.createNotification(appContext)

            if (notificationData.channel.isChannelEnabled(appContext)) {
                NotificationManagerCompat.from(appContext).notify(notificationData.id, notification)
            } else {
                throw SecurityException("알림 채널이 꺼져있습니다: ${notificationData.channel.id}")
            }
        }
    }

    override fun sendWorkResult(notificationData: WorkResultPushNotification) {
        sendNotification(notificationData).onFailure { workResultToasts.show(notificationData.notice) }
    }

    override fun cancelNotification(id: Int): Result<Unit> {
        return runCatching {
            NotificationManagerCompat.from(appContext).cancel(id)
        }
    }
}