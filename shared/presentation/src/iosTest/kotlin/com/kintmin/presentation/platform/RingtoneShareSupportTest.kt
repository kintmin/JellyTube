package com.kintmin.presentation.platform

import kotlin.test.Test
import kotlin.test.assertFalse

class RingtoneShareSupportTest {

    @Test
    fun `읽을 수 없는 버전은 지원하지 않는다`() {
        assertFalse(isRingtoneShareSupported(""))
        assertFalse(isRingtoneShareSupported("abc"))
    }
}
