package com.kintmin.data.local_db.mapper

import com.kintmin.data.local_db.mapper.toAudioFile
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.audio_media.model.AudioFile
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AudioMediaAudioFileMapperTest {

    private val fileManager = mockk<FileManager> {
        every { getAudioFileFullPath(any()) } answers { Result.success("/audio/${firstArg<String>()}") }
    }

    private fun entity(fileName: String?, uri: String?) = AudioMediaEntity(
        source = "fileShare://sha256/abc",
        name = "곡",
        artist = "",
        description = "",
        audioFileNameWithExt = fileName,
        deviceAudioUri = uri,
    )

    @Test
    fun `앱 파일명만 있으면 앱 폴더의 파일이다`() {
        assertEquals(AudioFile.App("/audio/a.m4a"), entity("a.m4a", null).toAudioFile(fileManager))
    }

    @Test
    fun `기기 URI 만 있으면 기기의 원본이다`() {
        assertEquals(AudioFile.Device(URI), entity(null, URI).toAudioFile(fileManager))
    }

    @Test
    fun `둘 다 있거나 둘 다 없으면 곡으로 읽지 않는다`() {
        assertThrows(IllegalStateException::class.java) { entity("a.m4a", URI).toAudioFile(fileManager) }
        assertThrows(IllegalStateException::class.java) { entity(null, null).toAudioFile(fileManager) }
    }
}

private const val URI = "content://media/external_primary/audio/media/7"
