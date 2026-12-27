package com.kintmin.domain.device_transfer.rule

import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationMelodyProject
import com.kintmin.domain.device_transfer.model.MigrationPlan
import com.kintmin.domain.device_transfer.model.MigrationPlaylist
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationThumbnailEdit
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.playlist.model.PlaylistType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MigrationFilesTest {

    private val audio = MigrationAudioMedia(
        id = 1, source = "s", name = "곡", artist = "", description = "", rawAudioDurationSeconds = 100,
        audioFile = MigrationAudioFile.App("a.m4a"), imageFileName = "a.jpg", lyricFileName = "a.lrc", tjKaraokeNumber = null,
        editedAudioFileName = "e.m4a", editedAudioDurationSeconds = 90, createdTimeMillis = 0,
    )
    private val deviceAudio = audio.copy(audioFile = MigrationAudioFile.Device("content://media/external/audio/media/1", "abc"))
    private val playlist = MigrationPlaylist(2, "A", "", "p.jpg", 1, PlaylistType.USER, 0)
    private val snapshot = MigrationSnapshot(listOf(audio), listOf(playlist), emptyList(), emptyList(), emptyList())

    @Test
    fun `음원 파일이 없는 곡은 뺀다`() {
        val result = MigrationFiles.keepAvailable(snapshot, available = setOf(MigrationFile(MigrationFileKind.IMAGE, "a.jpg")))

        assertTrue(result.audioMedias.isEmpty())
    }

    @Test
    fun `없는 부가 파일은 비우고 편집본이 없으면 편집 길이도 비운다`() {
        val result = MigrationFiles.keepAvailable(snapshot, available = setOf(MigrationFile(MigrationFileKind.AUDIO, "a.m4a")))

        val kept = result.audioMedias.single()
        assertNull(kept.imageFileName)
        assertNull(kept.lyricFileName)
        assertNull(kept.editedAudioFileName)
        assertNull(kept.editedAudioDurationSeconds)
        assertNull(result.playlists.single().customImageFileName)
    }

    @Test
    fun `파일이 다 있으면 그대로다`() {
        val all = MigrationFiles.referencedBy(snapshot.audioMedias, snapshot.playlists)

        assertEquals(snapshot, MigrationFiles.keepAvailable(snapshot, all))
    }

    @Test
    fun `기기 파일을 가리키는 곡은 옮겨 올 음원을 요구하지 않는다`() {
        val device = deviceAudio.copy(editedAudioFileName = null, editedAudioDurationSeconds = null)

        assertTrue(MigrationFiles.referencedBy(listOf(device), emptyList()).none { it.kind == MigrationFileKind.AUDIO })
    }

    @Test
    fun `기기 파일을 가리키는 곡은 받은 파일이 없으므로 이전에서 뺀다`() {
        val all = MigrationFiles.referencedBy(snapshot.audioMedias, snapshot.playlists)

        assertTrue(MigrationFiles.keepAvailable(snapshot.copy(audioMedias = listOf(deviceAudio)), all).audioMedias.isEmpty())
    }

    @Test
    fun `디렉터리를 벗어날 수 있는 이름은 거부한다`() {
        assertTrue(MigrationFiles.isSafeName("0f1e-uuid.m4a"))
        listOf("", ".", "..", "../a.m4a", "a/b.m4a", "..\\a.m4a", "a\u0000.m4a").forEach { name ->
            assertFalse(name, MigrationFiles.isSafeName(name))
        }
    }

    @Test
    fun `프로젝트에 얹은 음원은 온 파일만 가리키고 남의 기기 주소와 오지 않은 이름은 남기지 않는다`() {
        val materials = listOf(
            MelodyMaterial.AppAudio(1), MelodyMaterial.CopiedAudio("a.mp3", "온 것"),
            MelodyMaterial.CopiedAudio("../../databases/db", "오지 않은 것"), MelodyMaterial.DeviceAudio("content://1", "읽지 못한 것"),
        )
        val project = MigrationMelodyProject(
            name = "", score = MelodyScore(layers = materials.map { MelodyAudioLayer.initial(it, 1_000) }),
            createdTimeMillis = 1, changedTimeMillis = 1, savedTimeMillis = null, audioMediaId = null,
        )
        val snapshot = MigrationSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), melodyProjects = listOf(project))

        val kept = MigrationFiles.keepAvailable(snapshot, setOf(MigrationFile(MigrationFileKind.MELODY_MATERIAL, "a.mp3")))

        assertEquals(
            setOf(
                materials[0], materials[1],
                MelodyMaterial.DeviceAudio("", "오지 않은 것"), MelodyMaterial.DeviceAudio("", "읽지 못한 것"),
            ),
            kept.melodyProjects.single().score.materials,
        )
    }

    @Test
    fun `꾸민 썸네일의 그림은 없으면 옮길 파일에서 빼지만 곡의 음원은 없어도 빼지 않는다`() {
        val song = MigrationFile(MigrationFileKind.AUDIO, "a.m4a")
        val sticker = MigrationFile(MigrationFileKind.IMAGE, "sticker.webp")
        val plan = MigrationPlan(
            newAudioMedias = emptyList(), newPlaylists = emptyList(), trackAdditions = emptyList(), uncategorizedRemovals = emptyList(),
            editProjects = emptyList(), steps = emptyList(), playlistRefBySourceId = emptyMap(),
            audioMediaThumbnailEdits = listOf(MigrationThumbnailEdit(1, "{}", listOf(sticker.name))),
            requiredFiles = setOf(song, sticker),
        )

        assertEquals(setOf(song), MigrationFiles.withoutMissingEditImages(plan, available = emptySet()).requiredFiles)
        assertEquals(setOf(song, sticker), MigrationFiles.withoutMissingEditImages(plan, available = setOf(sticker)).requiredFiles)
    }
}
