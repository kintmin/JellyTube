package com.kintmin.log

import com.kintmin.log.model.SentryEvent
import com.kintmin.log.model.SentryParamName
import org.junit.Assert.assertEquals
import org.junit.Test

class SentryEventTest {

    @Test
    fun `값이 없는 파라미터는 보내지 않는다`() {
        val event = SentryEvent.FailedDownloadAudioMedia(source = "s", exception = Exception("e"))

        assertEquals(setOf(SentryParamName.Source.name, SentryParamName.ErrorMessage.name), event.attributes.keys)
    }
}
