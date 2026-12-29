package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.converter.MelodyScoreJson
import com.kintmin.data.local_db.dao.MelodyProjectDao
import com.kintmin.data.local_db.model.MelodyProjectEntity
import com.kintmin.domain.melody_studio.model.MelodyScore
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** 악보를 나중에 채우는 프로젝트 목록. */
class MelodyProjectListTest {

    private val score = MelodyScore(layers = emptyList())
    private val stored = MutableStateFlow(emptyList<MelodyProjectEntity>())
    private val repository = MelodyProjectRepositoryImpl(
        melodyProjectDao = mockk<MelodyProjectDao> { every { getVisibleListFlow() } returns stored },
        audioMediaDao = mockk(),
        audioMediaFacade = mockk(),
        fileManager = mockk(),
        aacEncoder = mockk(),
        melodySoundOpener = mockk(),
    )

    private fun project(id: Int, name: String = "새 멜로디", scoreJson: String = MelodyScoreJson.encode(score)) =
        MelodyProjectEntity(id = id, name = name, scoreJson = scoreJson, createdTime = 0, changedTime = 0)

    @Test
    fun `읽을 수 있는 프로젝트는 악보까지 채워지고 읽을 수 없는 것은 빠진다`() = runTest {
        stored.value = listOf(project(1), project(2, scoreJson = "{}"), project(3))

        val filled = repository.observeProjects().first { list -> list.all { it.score != null } }

        assertEquals(listOf(1 to score, 3 to score), filled.map { it.id to it.score })
    }

    @Test
    fun `목록이 다시 와도 이미 읽은 악보는 비지 않는다`() = runTest {
        stored.value = listOf(project(1))
        val projects = repository.observeProjects().stateIn(backgroundScope)
        projects.first { list -> list.all { it.score != null } }

        stored.value = listOf(project(1, name = "바꾼 이름"))

        assertNotNull(projects.first { it.single().name == "바꾼 이름" }.single().score)
    }
}
