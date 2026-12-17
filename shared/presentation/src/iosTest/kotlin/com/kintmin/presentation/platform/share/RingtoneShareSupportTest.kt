package com.kintmin.presentation.platform.share

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RingtoneShareSupportTest {

    @Test
    fun `주 버전이 26 이상이면 지원하고 그 아래는 지원하지 않는다`() {
        assertTrue(isRingtoneShareSupported("26.0"))
        assertTrue(isRingtoneShareSupported("27.2.1"))
        assertFalse(isRingtoneShareSupported("25.9"))
        assertFalse(isRingtoneShareSupported("18.6.2"))
    }

    @Test
    fun `읽을 수 없는 버전은 지원하지 않는다`() {
        assertFalse(isRingtoneShareSupported(""))
        assertFalse(isRingtoneShareSupported("abc"))
    }
}
