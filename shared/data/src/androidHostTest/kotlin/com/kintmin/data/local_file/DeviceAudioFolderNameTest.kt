package com.kintmin.data.local_file

import org.junit.Assert.assertNotEquals
import org.junit.Test

class DeviceAudioFolderNameTest {

    @Test
    fun `내장 저장소와 SD 카드의 같은 상대 경로는 다른 폴더다`() {
        assertNotEquals(
            deviceAudioFolderName(volumeName = "external_primary", relativePath = "Music/"),
            deviceAudioFolderName(volumeName = "1234-abcd", relativePath = "Music/"),
        )
    }
}
