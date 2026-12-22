package com.kintmin.jellytube.push_notification.notifications

import android.content.Context
import androidx.core.app.NotificationCompat
import com.kintmin.jellytube.R
import com.kintmin.jellytube.intent.IntentRequestCode
import com.kintmin.jellytube.intent.workResultPendingIntent
import com.kintmin.jellytube.push_notification.PushNotificationIdGenerator
import com.kintmin.jellytube.push_notification.channels.MelodySaveResultChannel
import com.kintmin.presentation.port.background_work.WorkResultNotice

data class MelodySaveResultNotification(
    override val notice: WorkResultNotice.MelodySave,
) : WorkResultPushNotification() {

    override val id = PushNotificationIdGenerator.random()
    override val channel = MelodySaveResultChannel

    override fun buildNotification(context: Context) =
        NotificationCompat.Builder(context, channel.id)
            .setContentTitle(notice.title)
            .setContentText(notice.body)
            .setSmallIcon(R.drawable.ic_stat_music_note)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(
                context.workResultPendingIntent(IntentRequestCode.MELODY_SAVE_RESULT_NOTIFICATION, notice.deepLink),
            )
            .build()
}
