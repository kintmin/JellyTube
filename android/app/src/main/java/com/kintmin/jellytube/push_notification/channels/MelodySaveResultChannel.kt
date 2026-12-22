package com.kintmin.jellytube.push_notification.channels

import android.app.NotificationManager

data object MelodySaveResultChannel : PushNotificationChannel {
    override val id = "melody_save_result_channel"
    override val name = "멜로디 저장 결과"
    override val description = "만든 멜로디를 곡으로 저장하는 일이 끝났을 때 받을 알림 채널입니다."
    override val importance = NotificationManager.IMPORTANCE_MAX
}
