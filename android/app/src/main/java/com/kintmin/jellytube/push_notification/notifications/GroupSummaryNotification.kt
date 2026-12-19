package com.kintmin.jellytube.push_notification.notifications

import android.content.Context
import androidx.core.app.NotificationCompat
import com.kintmin.jellytube.R
import com.kintmin.jellytube.push_notification.channels.PushNotificationChannel

/** Android 16 은 요약 없는 그룹을 다른 알림과 강제로 묶는다. 자식이 하나면 화면에는 자식만 보인다. */
data class GroupSummaryNotification(
    override val id: Int,
    override val channel: PushNotificationChannel,
) : PushNotification() {

    override fun buildNotification(context: Context) =
        NotificationCompat.Builder(context, channel.id)
            .setSmallIcon(R.drawable.ic_stat_music_note)
            .setGroup(channel.id)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .build()
}
