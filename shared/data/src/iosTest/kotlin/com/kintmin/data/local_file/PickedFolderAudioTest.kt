package com.kintmin.data.local_file

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PickedFolderAudioTest {

    @Test
    fun `파일 이름에 구분자가 있어도 되찾는다`() {
        val picked = PickedFolderAudio(bookmark = "Ym9va21hcms+/w==", fileName = "봄: 노래 1.mp3")

        assertEquals(picked, PickedFolderAudio.decode(picked.encode()))
    }

    @Test
    fun `파일 주소는 폴더 음원이 아니다`() {
        assertNull(PickedFolderAudio.decode("file:///tmp/song.mp3"))
    }
}
