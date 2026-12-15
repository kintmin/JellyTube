package com.kintmin.data.file_share

import com.kintmin.domain.device_transfer.rule.MigrationFiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceAudioTransferNameTest {

    @Test
    fun `이름에서 URI 를 되찾고 확장자를 붙여도 그대로다`() {
        val name = DeviceAudioTransferName.withExt(DeviceAudioTransferName.build(SOURCE, URI), "mp3")

        assertTrue(name.endsWith(".mp3"))
        assertEquals(URI, DeviceAudioTransferName.uriOf(name))
        assertEquals(name, DeviceAudioTransferName.withExt(name, "flac"))
    }

    @Test
    fun `받는 쪽이 안전한 이름으로 받는다`() {
        assertTrue(MigrationFiles.isSafeName(DeviceAudioTransferName.withExt(DeviceAudioTransferName.build(SOURCE, URI), "mp3")))
    }

    @Test
    fun `같은 URI 라도 내용이 다르면 이름이 다르다`() {
        assertNotEquals(
            DeviceAudioTransferName.build("aaa", URI),
            DeviceAudioTransferName.build("bbb", URI),
        )
    }

    @Test
    fun `앱 파일 이름은 기기 곡이 아니다`() {
        assertNull(DeviceAudioTransferName.uriOf("0f8e5c1a-uuid.m4a"))
    }

    @Test
    fun `device 로 시작해도 원본 주소로 풀리지 않으면 기기 곡이 아니다`() {
        assertNull(DeviceAudioTransferName.uriOf("device.watch?v=abc.m4a"))
    }
}

private const val SOURCE = "deadbeef"
private const val URI = "content://media/external_primary/audio/media/123"
