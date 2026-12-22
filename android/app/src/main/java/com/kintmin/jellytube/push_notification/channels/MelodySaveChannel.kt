package com.kintmin.jellytube.push_notification.channels

import android.app.NotificationManager

data object MelodySaveChannel : PushNotificationChannel {
    override val id = "melody_save_channel"
    override val name = "멜로디 저장 현황"
    override val description = "만든 멜로디를 곡으로 저장하는 동안 보여주는 알림 채널입니다."
    override val importance = NotificationManager.IMPORTANCE_LOW
}
