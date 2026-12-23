package com.kintmin.jellytube.push_notification.notifications

import android.content.Context
import androidx.core.app.NotificationCompat
import com.kintmin.jellytube.push_notification.channels.MelodySaveChannel

class MelodySaveNotification(
    override val id: Int,
) : PushNotification() {

    override val channel = MelodySaveChannel

    override fun buildNotification(context: Context) =
        NotificationCompat.Builder(context, channel.id)
            .setContentTitle("멜로디를 곡으로 저장 중...")
            .setContentText("잠시만 기다려 주세요.")
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setProgress(0, 0, true)
            .build()
}
