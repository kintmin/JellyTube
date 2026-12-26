package com.kintmin.data.local_db.dao

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kintmin.data.local_db.database.JellyTubeDatabase
import com.kintmin.data.local_db.model.AnsweredQuestionEntity
import com.kintmin.data.local_db.model.AnsweredSessionDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** 실기기/에뮬레이터에서 실행한다(Room + BundledSQLiteDriver). */
@RunWith(AndroidJUnit4::class)
class AnsweredQuestionDaoTest {

    private lateinit var db: JellyTubeDatabase

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder<JellyTubeDatabase>(context = ApplicationProvider.getApplicationContext())
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun 한_판에서_답한_것을_하나로_모으고_맞힌_것만_센다() = runTest {
        val dao = db.answeredQuestionDao()
        dao.insertAllIgnoringExisting(
            listOf(
                answered(at = 1, session = 100, mode = "ARCADE_MIX", isCorrect = true),
                answered(at = 2, session = 100, mode = "ARCADE_MIX", isCorrect = false),
                answered(at = 3, session = 100, mode = "ARCADE_MIX", isCorrect = true),
                answered(at = 4, session = 200, mode = "ARCADE_GAME", isCorrect = false),
            ),
        )

        assertEquals(
            setOf(
                AnsweredSessionDto(mode = "ARCADE_MIX", lesson = "CHORD_TRIAD", correctCount = 2),
                AnsweredSessionDto(mode = "ARCADE_GAME", lesson = "CHORD_TRIAD", correctCount = 0),
            ),
            dao.getSessionListFlow().first().toSet(),
        )
    }

    private fun answered(at: Long, session: Long, mode: String, isCorrect: Boolean) = AnsweredQuestionEntity(
        answeredAt = at,
        sessionStartedAt = session,
        mode = mode,
        lesson = "CHORD_TRIAD",
        choices = "MAJOR,MINOR",
        answer = "MAJOR",
        chosen = if (isCorrect) "MAJOR" else "MINOR",
        elapsedMs = 1_000,
    )
}
