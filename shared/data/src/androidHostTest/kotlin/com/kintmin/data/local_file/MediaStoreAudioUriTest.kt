package com.kintmin.data.local_file

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaStoreAudioUriTest {

    @Test
    fun `선택기의 오디오 문서는 MediaStore 음원 항목으로 바뀐다`() {
        assertEquals(
            "content://media/external/audio/media/123",
            MediaStoreAudioUri.of("content://com.android.providers.media.documents/document/audio%3A123"),
        )
    }

    @Test
    fun `음악 앱이 공유한 MediaStore 음원 주소는 그대로 쓴다`() {
        assertEquals(
            "content://media/external_primary/audio/media/9",
            MediaStoreAudioUri.of("content://media/external_primary/audio/media/9"),
        )
    }

    @Test
    fun `음원이 아니거나 MediaStore 밖의 문서는 바꾸지 않는다`() {
        assertNull(MediaStoreAudioUri.of("content://com.android.providers.media.documents/document/video%3A1"))
        assertNull(MediaStoreAudioUri.of("content://media/external/video/media/1"))
        assertNull(MediaStoreAudioUri.of("content://com.google.android.apps.docs.storage/document/acc%3D1%3Bdoc%3D2"))
        assertNull(MediaStoreAudioUri.of("content://com.android.providers.downloads.documents/document/msf%3A5"))
    }
}
