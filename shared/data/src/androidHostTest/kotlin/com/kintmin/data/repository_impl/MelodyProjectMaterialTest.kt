package com.kintmin.data.repository_impl

import com.kintmin.data.engine.aac_encoder.AacEncoder
import com.kintmin.data.engine.melody_sound.MelodySoundOpener
import com.kintmin.data.local_db.converter.MelodyScoreJson
import com.kintmin.data.local_db.dao.AudioMediaDao
import com.kintmin.data.local_db.dao.MelodyProjectDao
import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.AudioMediaWithSecretDto
import com.kintmin.data.local_db.model.MelodyProjectEntity
import com.kintmin.data.local_file.FileManager
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyMaterialMissing
import com.kintmin.domain.melody_studio.model.MelodyMaterialShortened
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.model.MelodySound
import com.kintmin.domain.melody_studio.port.MelodyPcm
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 멜로디에 얹은 음원을 여닫고 복사본을 치우는 규칙. */
class MelodyProjectMaterialTest {

    private val song = MutableStateFlow<AudioMediaWithSecretDto?>(AudioMediaWithSecretDto(entity, isSecret = false))
    private val projects = mutableListOf<MelodyProjectEntity>()
    private val copies = mutableSetOf<String>()

    private val opened = mutableListOf<String>()
    private val openLocations = MutableStateFlow(emptySet<String>())
    private var decoded = CompletableDeferred(Unit)
    private val brokenLocations = mutableSetOf<String>()
    private var isEncoded = false
    private var duringEncode: suspend (render: (FloatArray, Int) -> Unit) -> Result<Unit> = { Result.success(Unit) }

    private val opener = object : MelodySoundOpener {
        override fun open(location: String): Flow<MelodySound> = flow {
            if (location in brokenLocations) error("읽을 수 없는 음원")
            opened += location
            openLocations.value += location
            try {
                val pcm = FakePcm { location in openLocations.value }
                emit(MelodySound.Playable(pcm, isComplete = false))
                decoded.await()
                emit(MelodySound.Playable(pcm, isComplete = true))
                awaitCancellation()
            } finally {
                openLocations.value -= location
            }
        }
    }

    private val repository = MelodyProjectRepositoryImpl(
        melodyProjectDao = mockk<MelodyProjectDao> {
            coEvery { getAll() } answers { projects.toList() }
            coEvery { getById(any()) } answers { projects.find { it.id == firstArg() } }
            coEvery { deleteById(any()) } answers { projects.removeAll { it.id == firstArg() } }
        },
        audioMediaDao = mockk<AudioMediaDao> { every { getAudioMediaWithSecretFlow(SONG_ID) } returns song },
        audioMediaFacade = mockk(relaxed = true),
        fileManager = mockk<FileManager> {
            every { getAudioFileFullPath(any()) } answers { Result.success("/audio/${firstArg<String>()}") }
            every { getMelodyMaterialFullPath(any()) } answers { Result.success("/materials/${firstArg<String>()}") }
            every { getFileNameWithExt(any()) } answers { Result.success(firstArg<String>().substringAfterLast('/')) }
            coEvery { listMelodyMaterialFullPaths() } answers { Result.success(copies.map { "/materials/$it" }) }
            coEvery { deleteFileAtFullPath(any()) } answers {
                copies -= firstArg<String>().substringAfterLast('/')
                Result.success(Unit)
            }
            coEvery { getAudioTitle(any()) } returns Result.success("파일")
            coEvery { resolveDeviceAudioUri(any()) } returns Result.success(null)
            coEvery { copyMelodyMaterial(any()) } answers {
                copies += "imported.mp3"
                Result.success("imported.mp3")
            }
        },
        aacEncoder = object : AacEncoder {
            override suspend fun encode(
                outputFileFullPath: String,
                sampleRate: Int,
                frameCount: Long,
                render: (out: FloatArray, frameCount: Int) -> Unit,
            ): Result<Unit> {
                return duringEncode(render).also { isEncoded = it.isSuccess }
            }
        },
        melodySoundOpener = opener,
    )

    private fun project(id: Int, vararg materials: MelodyMaterial, durationMs: Long = 1_000) = MelodyProjectEntity(
        id = id,
        name = "새 멜로디",
        scoreJson = MelodyScoreJson.encode(
            MelodyScore(layers = materials.map { MelodyAudioLayer(it, AudioEditTimeline.initial(durationMs)) }),
        ),
        createdTime = 0,
        changedTime = 0,
    )

    private suspend fun save(projectId: Int) = repository.saveAsNewAudioMedia(projectId, "곡", null, false)

    @Test
    fun `곡이 비밀 곡이 되면 바로 닫고 끊긴 것으로 보인다`() = runTest {
        val sound = repository.openSound(MelodyMaterial.AppAudio(SONG_ID)).stateIn(backgroundScope)
        sound.first { it is MelodySound.Playable }

        song.value = AudioMediaWithSecretDto(entity, isSecret = true)

        assertEquals(MelodySound.Disconnected, sound.first { it !is MelodySound.Playable })
        assertEquals(null, repository.observeMaterialSource(MelodyMaterial.AppAudio(SONG_ID)).first())
        openLocations.first { it.isEmpty() }
    }

    @Test
    fun `지운 곡과 읽지 못하는 음원은 끊긴 것으로 보인다`() = runTest {
        song.value = null
        brokenLocations += "content://1"

        assertEquals(MelodySound.Disconnected, repository.openSound(MelodyMaterial.AppAudio(SONG_ID)).first())
        assertEquals(MelodySound.Disconnected, repository.openSound(MelodyMaterial.DeviceAudio("content://1", "파일")).first())
    }

    @Test
    fun `끊긴 음원은 다시 열면 바로 새로 읽는다`() = runTest {
        val material = MelodyMaterial.DeviceAudio("content://1", "파일")
        brokenLocations += "content://1"
        assertEquals(MelodySound.Disconnected, repository.openSound(material).first())

        brokenLocations.clear()

        assertEquals(true, repository.openSound(material).first() is MelodySound.Playable)
    }

    @Test
    fun `같은 음원을 함께 열면 한 번만 푼다`() = runTest {
        val material = MelodyMaterial.AppAudio(SONG_ID)
        repository.openSound(material).stateIn(backgroundScope)
        repository.openSound(material).stateIn(backgroundScope)

        assertEquals(listOf("/audio/song.m4a"), opened)
    }

    @Test
    fun `곡으로 저장할 때 음원을 끝까지 푼 뒤에 섞는다`() = runTest {
        projects += project(1, MelodyMaterial.AppAudio(SONG_ID))
        decoded = CompletableDeferred()

        val saving = async { save(1) }
        openLocations.first { it.isNotEmpty() }
        assertFalse(isEncoded)
        decoded.complete(Unit)
        saving.await()

        assertTrue(isEncoded)
    }

    @Test
    fun `끊긴 음원이 하나라도 있으면 곡으로 저장하지 않는다`() = runTest {
        brokenLocations += "content://1"
        projects += project(1, MelodyMaterial.AppAudio(SONG_ID), MelodyMaterial.DeviceAudio("content://1", "파일"))

        assertTrue(save(1).exceptionOrNull() is MelodyMaterialMissing)
        assertFalse(isEncoded)
    }

    @Test
    fun `저장하는 사이 곡의 편집본이 바뀌면 새 소리로 다시 저장한다`() = runTest {
        projects += project(1, MelodyMaterial.AppAudio(SONG_ID))
        duringEncode = { render ->
            if (song.value?.audioMedia?.editedAudioFileNameWithExt == null) {
                song.value = AudioMediaWithSecretDto(entity.copy(editedAudioFileNameWithExt = "edited.m4a"), isSecret = false)
                openLocations.first { "/audio/song.m4a" !in it }
            }
            runCatching { render(FloatArray(2), 1) }
        }

        save(1)

        assertTrue(isEncoded)
        assertEquals("/audio/edited.m4a", opened.last())
    }

    @Test
    fun `저장하는 사이 비밀 곡이 되면 저장하지 않는다`() = runTest {
        projects += project(1, MelodyMaterial.AppAudio(SONG_ID))
        duringEncode = { render ->
            song.value = AudioMediaWithSecretDto(entity, isSecret = true)
            openLocations.first { it.isEmpty() }
            runCatching { render(FloatArray(2), 1) }
        }

        assertTrue(save(1).exceptionOrNull() is MelodyMaterialMissing)
        assertFalse(isEncoded)
    }

    @Test
    fun `얹은 곡이 배치보다 짧아졌으면 소리가 빠진 채 저장하지 않는다`() = runTest {
        projects += project(1, MelodyMaterial.AppAudio(SONG_ID), durationMs = 60_000)

        assertTrue(save(1).exceptionOrNull() is MelodyMaterialShortened)
        assertFalse(isEncoded)
    }

    @Test
    fun `정리는 어느 프로젝트도 쓰지 않는 복사본만 지운다`() = runTest {
        projects += project(1, MelodyMaterial.CopiedAudio("used.mp3", "파일"))
        copies += setOf("used.mp3", "unused.mp3", "undoable.mp3")
        repository.openSound(MelodyMaterial.CopiedAudio("undoable.mp3", "파일")).stateIn(backgroundScope)
        repository.importMaterial("content://picked").getOrThrow()

        repository.deleteUnusedMaterials().getOrThrow()

        assertEquals(setOf("used.mp3", "undoable.mp3", "imported.mp3"), copies)
    }

    @Test
    fun `읽지 못하는 프로젝트가 있으면 복사본을 지우지 않는다`() = runTest {
        projects += project(1).copy(scoreJson = "모르는 형식")
        copies += "unknown.mp3"

        assertTrue(repository.deleteUnusedMaterials().isFailure)
        assertEquals(setOf("unknown.mp3"), copies)
    }

    @Test
    fun `프로젝트를 지우면 다른 프로젝트가 쓰지 않는 복사본도 지운다`() = runTest {
        projects += project(1, MelodyMaterial.CopiedAudio("own.mp3", "파일"), MelodyMaterial.CopiedAudio("shared.mp3", "파일"))
        projects += project(2, MelodyMaterial.CopiedAudio("shared.mp3", "파일"))
        copies += setOf("own.mp3", "shared.mp3")
        repository.openSound(MelodyMaterial.CopiedAudio("own.mp3", "파일")).first()

        repository.deleteProject(1).getOrThrow()

        assertEquals(setOf("shared.mp3"), copies)
    }

    private companion object {
        const val SONG_ID = 7
        val entity = AudioMediaEntity(
            id = SONG_ID, source = "source", name = "곡", artist = "", description = "",
            rawAudioDurationSeconds = 1, audioFileNameWithExt = "song.m4a",
        )
    }
}

private class FakePcm(private val isOpen: () -> Boolean) : MelodyPcm {
    override val sampleRate = 48_000
    override val durationMs = 1_000L
    override fun read(startFrame: Long, out: FloatArray, frameCount: Int) {
        check(isOpen()) { "닫힌 음원" }
        out.fill(0f)
    }
}
