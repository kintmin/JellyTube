package com.kintmin.data.local_file

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PickedFolderAudioTest {

    @Test
    fun `파일 이름에 구분자가 있어도 되찾는다`() {
        val picked = PickedFolderAudio(folderKey = "3", fileName = "봄: 노래/1.mp3")

        assertEquals(picked, PickedFolderAudio.decode(picked.encode()))
    }

    @Test
    fun `파일 주소는 폴더 음원이 아니다`() {
        assertNull(PickedFolderAudio.decode("file:///tmp/song.mp3"))
    }

    @Test
    fun `폴더마다 다른 키로 bookmark 를 되찾는다`() {
        val folders = PickedFolders()
        val first = folders.register("bookmark-a")
        val second = folders.register("bookmark-b")

        assertEquals("bookmark-a", folders.bookmark(first))
        assertEquals("bookmark-b", folders.bookmark(second))
    }

    @Test
    fun `등록하지 않은 키는 bookmark 가 없다`() {
        assertNull(PickedFolders().bookmark("0"))
    }
}
