package com.kintmin.presentation.ui.playlist_edit.dialog

import org.junit.Assert.assertEquals
import org.junit.Test

class DeleteAudioMediaMessageTest {

    @Test
    fun `기기 곡 하나는 앱에서만 지우고 원본이 남는다고 알린다`() {
        assertEquals(
            "'밤편지' 곡을 앱에서 지웁니다.\n모든 플레이리스트에서 사라집니다.\n" +
                "기기의 원본 파일은 남아 있어, 그 폴더를 다시 등록하면 돌아옵니다.",
            deleteAudioMediaMessage(count = 1, deviceCount = 1, redownloadableCount = 0, audioMediaName = "밤편지"),
        )
    }

    @Test
    fun `모두 기기 곡이면 다시 받으라는 말을 하지 않는다`() {
        assertEquals(
            "3곡을 앱에서 지웁니다.\n모든 플레이리스트에서 사라집니다.\n" +
                "기기의 원본 파일은 남아 있어, 그 폴더를 다시 등록하면 돌아옵니다.",
            deleteAudioMediaMessage(count = 3, deviceCount = 3, redownloadableCount = 0, audioMediaName = null),
        )
    }

    @Test
    fun `섞여 있으면 기기 곡과 다시 받을 수 없는 곡을 각각 센다`() {
        assertEquals(
            "음원 파일 5개를 지웁니다.\n모든 플레이리스트에서 사라집니다.\n" +
                "기기에 연결된 2곡은 원본 파일이 남아, 그 폴더를 다시 등록하면 돌아옵니다.\n" +
                "유튜브에서 받지 않은 1곡은 다시 받을 수 없습니다.",
            deleteAudioMediaMessage(count = 5, deviceCount = 2, redownloadableCount = 2, audioMediaName = null),
        )
    }

    @Test
    fun `기기 곡과 유튜브 곡만 있으면 다시 다운로드하라고 알린다`() {
        assertEquals(
            "음원 파일 3개를 지웁니다.\n모든 플레이리스트에서 사라집니다.\n" +
                "기기에 연결된 1곡은 원본 파일이 남아, 그 폴더를 다시 등록하면 돌아옵니다.\n" +
                "다시 다운로드해야 재생할 수 있습니다.",
            deleteAudioMediaMessage(count = 3, deviceCount = 1, redownloadableCount = 2, audioMediaName = null),
        )
    }

    @Test
    fun `유튜브 곡이 아닌 앱 곡 하나는 다시 받을 수 없다고 알린다`() {
        assertEquals(
            "'녹음' 음원 파일을 지웁니다.\n모든 플레이리스트에서 사라집니다.\n" +
                "유튜브에서 받은 곡이 아니라 다시 받을 수 없습니다.",
            deleteAudioMediaMessage(count = 1, deviceCount = 0, redownloadableCount = 0, audioMediaName = "녹음"),
        )
    }
}
