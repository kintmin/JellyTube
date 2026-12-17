package com.kintmin.data.local_file

import okio.FileSystem
import okio.Path
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MoveFromCachesTest {

    private val fileSystem = FileSystem.SYSTEM
    private val root = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "move-from-caches-${Random.nextLong().toULong()}"
    private val caches = root / "Caches"
    private val directory = root / "downloaded"

    init {
        fileSystem.createDirectories(caches)
        fileSystem.createDirectories(directory)
    }

    @AfterTest
    fun cleanUp() = fileSystem.deleteRecursively(root)

    private fun write(path: Path, text: String) {
        path.parent?.let(fileSystem::createDirectories)
        fileSystem.write(path) { writeUtf8(text) }
    }

    private fun read(path: Path) = fileSystem.read(path) { readUtf8() }

    @Test
    fun `음정 모델 폴더와 풀어 둔 사전만 옮긴다`() {
        write(caches / KARAOKE_PITCH / "model.ort", "model")
        write(caches / "ipadic-bb033e33.bin", "dict")
        write(caches / "ipadic-bb033e33.bin.tmp", "partial")
        write(caches / "other.txt", "other")

        val failures = moveFromCaches(caches, directory, fileSystem)

        assertEquals(emptyList(), failures)
        assertEquals("model", read(directory / KARAOKE_PITCH / "model.ort"))
        assertEquals("dict", read(directory / "ipadic-bb033e33.bin"))
        assertFalse(fileSystem.exists(caches / KARAOKE_PITCH))
        assertFalse(fileSystem.exists(caches / "ipadic-bb033e33.bin"))
        assertTrue(fileSystem.exists(caches / "ipadic-bb033e33.bin.tmp"))
        assertTrue(fileSystem.exists(caches / "other.txt"))
    }

    @Test
    fun `이미 옮긴 것이 있으면 그것을 두고 Caches 의 것을 지운다`() {
        write(directory / KARAOKE_PITCH / "model.ort", "new")
        write(caches / KARAOKE_PITCH / "old.ort", "old")

        moveFromCaches(caches, directory, fileSystem)

        assertEquals("new", read(directory / KARAOKE_PITCH / "model.ort"))
        assertFalse(fileSystem.exists(directory / KARAOKE_PITCH / "old.ort"))
        assertFalse(fileSystem.exists(caches / KARAOKE_PITCH))
    }

    @Test
    fun `옮기지 못해도 던지지 않고 실패를 돌려준다`() {
        write(caches / "ipadic-bb033e33.bin", "dict")
        fileSystem.deleteRecursively(directory)

        val failures = moveFromCaches(caches, directory, fileSystem)

        assertEquals(1, failures.size)
        assertTrue(fileSystem.exists(caches / "ipadic-bb033e33.bin"))
    }
}
