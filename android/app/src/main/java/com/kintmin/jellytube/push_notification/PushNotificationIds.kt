package com.kintmin.jellytube.push_notification

object PushNotificationIds {
    const val DOWNLOAD = 1
    const val SENSOR_STEP = 3
    const val FILE_SHARE_SERVER = 4
}

/** 알림 id 와 같은 공간을 쓰므로 PushNotificationIds 와 겹치지 않게 둔다. */
object PushNotificationGroupSummaryIds {
    const val STEP = 5
    const val FILE_SHARE = 6
}

object PushNotificationIdGenerator {

    fun random(): Int {
        return kotlin.random.Random.nextInt(
            from = 10_000,  // PushNotificationIds 의 최대 id가 10000 미만이라고 가정
            until = Int.MAX_VALUE
        )
    }
}