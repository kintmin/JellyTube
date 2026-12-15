package com.kintmin.ios.notification

import com.kintmin.presentation.port.background_work.WorkResultNotice
import kotlin.test.Test
import kotlin.test.assertEquals

class IosLocalNotificationTest {

    @Test
    fun `알림에 실은 딥링크를 탭에서 그대로 읽는다`() {
        val notice = WorkResultNotice.Download.Success(artist = "가수", name = "곡", playlistId = 1, audioMediaId = 2)

        val content = IosLocalNotification.contentOf(notice)

        assertEquals(notice.deepLink, localNotificationDeepLinkOf(content.userInfo))
    }
}
