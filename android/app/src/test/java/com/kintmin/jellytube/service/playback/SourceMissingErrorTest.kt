package com.kintmin.jellytube.service.playback

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SourceMissingErrorTest {

    @Test
    fun `음원 권한을 잃어 난 오류는 코드가 불분명해도 원본이 끊긴 것이다`() {
        val cause = IOException(SecurityException("Permission Denial"))

        assertTrue(isSourceMissing(PlaybackException.ERROR_CODE_IO_UNSPECIFIED, cause))
    }

    @Test
    fun `기기 원본을 열지 못한 곡은 끊긴 곡으로 적는다`() {
        assertEquals(7, unavailableAudioMediaId("7", "content://media/external/audio/media/3"))
    }

    @Test
    fun `편집본 파일을 열지 못한 곡은 끊긴 곡으로 적지 않는다`() {
        assertNull(unavailableAudioMediaId("7", "file:///data/edited.m4a"))
    }
}
