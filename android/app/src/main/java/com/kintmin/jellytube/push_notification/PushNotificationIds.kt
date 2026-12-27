package com.kintmin.jellytube.push_notification

object PushNotificationIds {
    const val DOWNLOAD = 1
    const val SENSOR_STEP = 3
    const val FILE_SHARE_SERVER = 4
    const val STEP_GROUP_SUMMARY = 5
    const val FILE_SHARE_GROUP_SUMMARY = 6
}

object PushNotificationIdGenerator {

    fun random(): Int {
        return kotlin.random.Random.nextInt(
            from = 10_000,  // PushNotificationIds 의 최대 id가 10000 미만이라고 가정
            until = Int.MAX_VALUE
        )
    }
}