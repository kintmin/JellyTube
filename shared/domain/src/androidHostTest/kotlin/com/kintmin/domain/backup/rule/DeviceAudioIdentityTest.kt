package com.kintmin.domain.backup.rule

import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceAudioIdentityTest {

    private fun audio(id: Int, source: String, file: MigrationAudioFile) = MigrationAudioMedia(
        id = id, source = source, name = "곡$id", artist = "", description = "", rawAudioDurationSeconds = 1,
        audioFile = file, imageFileName = null, lyricFileName = null, tjKaraokeNumber = null,
        editedAudioFileName = null, editedAudioDurationSeconds = null, createdTimeMillis = 0,
    )

    private fun snapshot(vararg audios: MigrationAudioMedia) =
        MigrationSnapshot(audios.toList(), emptyList(), emptyList(), emptyList(), emptyList())

    private val target = snapshot(
        audio(7, "fileShare://sha256/abc", MigrationAudioFile.Device("content://media/external/audio/media/9", "abc")),
    )

    @Test
    fun `내용이 같은 기기 곡은 주소가 달라도 이 기기의 그 곡으로 본다`() {
        val backup = snapshot(audio(1, "https://youtu.be/a", MigrationAudioFile.Device("content://media/external/audio/media/1", "abc")))

        assertEquals("fileShare://sha256/abc", backup.withExistingDeviceAudioSources(target).audioMedias.single().source)
    }

    @Test
    fun `내용이 다르면 그대로 둔다`() {
        val backup = snapshot(
            audio(1, "https://youtu.be/a", MigrationAudioFile.Device("content://media/external/audio/media/9", "def")),
            audio(2, "https://youtu.be/b", MigrationAudioFile.App("b.m4a")),
        )

        assertEquals(backup, backup.withExistingDeviceAudioSources(target))
    }
}
