package com.kintmin.jellytube.push_notification.notifications

import android.content.Context
import androidx.core.app.NotificationCompat
import com.kintmin.jellytube.push_notification.PushNotificationIds
import com.kintmin.jellytube.push_notification.channels.FileShareChannel
import com.kintmin.jellytube.service.file_share.FileShareForegroundService

data object FileShareServerNotification : PushNotification() {

    override val id = PushNotificationIds.FILE_SHARE_SERVER
    override val channel = FileShareChannel

    override fun buildNotification(context: Context) =
        NotificationCompat.Builder(context, channel.id)
            .setContentTitle("PC 파일 공유 받기 실행 중")
            .setContentText("탭하거나 알림을 지우면 파일 공유 받기를 종료합니다.")
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setGroup(channel.id)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(FileShareForegroundService.stopPendingIntent(context))
            .setDeleteIntent(FileShareForegroundService.stopPendingIntent(context))
            .addAction(
                android.R.drawable.ic_delete,
                "종료",
                FileShareForegroundService.stopPendingIntent(context),
            )
            .build()
}
