package com.kintmin.jellytube.push_notification.notifications

import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationCompat
import com.kintmin.jellytube.R
import com.kintmin.jellytube.intent.stepScreenPendingIntent
import com.kintmin.jellytube.push_notification.PushNotificationIds
import com.kintmin.jellytube.push_notification.channels.StepSensorChannel

data class SensorStepNotification(
    val stepSensorStepCount: Int,
) : PushNotification() {

    override val id = PushNotificationIds.SENSOR_STEP
    override val channel = StepSensorChannel

    override fun buildNotification(context: Context): Notification =
        NotificationCompat.Builder(context, channel.id)
            .setContentTitle("%,d걸음".format(stepSensorStepCount))
            .setSmallIcon(R.drawable.ic_stat_walk)
            .setGroup(channel.id)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(context.stepScreenPendingIntent())
            .setOngoing(true)
            .setAutoCancel(false)
            .build()
}
