package com.kintmin.jellytube.push_notification.notifications

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import com.kintmin.jellytube.intent.stepScreenPendingIntent
import com.kintmin.jellytube.push_notification.PushNotificationIds
import com.kintmin.jellytube.push_notification.channels.StepSensorChannel

data class SensorStepNotification(
    val stepSensorStepCount: Int,
) : PushNotification() {

    override val id = PushNotificationIds.SENSOR_STEP
    override val channel = StepSensorChannel

    // 커스텀 레이아웃(RemoteViews)을 쓰지 않는다. Android 16 은 업데이트 직후 SystemUI 가 앱 리소스를
    // 찾지 못해 레이아웃 inflate 에 실패하고, 포그라운드 서비스 알림이면 시스템이 앱을 죽인다.
    override fun buildNotification(context: Context): Notification =
        NotificationCompat.Builder(context, channel.id)
            .setContentTitle("걸음수 %,d".format(stepSensorStepCount))
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setGroup(channel.id)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(context.stepScreenPendingIntent())
            .setOngoing(true)
            .setAutoCancel(false)
            .build()
}
