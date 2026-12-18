package com.kintmin.jellytube.push_notification.notifications

import com.kintmin.presentation.port.background_work.WorkResultNotice

/** 작업이 끝나 한 번 띄우는 알림. 띄울 수 없으면 앱 안에서 대신 알릴 결과를 함께 든다. */
abstract class WorkResultPushNotification : PushNotification() {

    abstract val notice: WorkResultNotice
}
