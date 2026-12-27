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
class EarTrainingRecordDaoTest {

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
    fun 한_판에서_답한_것을_하나로_모으고_맞힌_것과_틀린_것을_가른다() = runTest {
        val dao = db.earTrainingRecordDao()
        dao.insertNewAnsweredQuestions(
            listOf(
                answered(at = 1, session = 100, mode = "ARCADE_MIX", isCorrect = true),
                answered(at = 2, session = 100, mode = "ARCADE_MIX", isCorrect = false),
                answered(at = 3, session = 100, mode = "ARCADE_MIX", isCorrect = true),
                answered(at = 4, session = 200, mode = "ARCADE_GAME", isCorrect = false),
            ),
        )

        assertEquals(
            setOf(
                AnsweredSessionDto(100, "ARCADE_MIX", "CHORD_TRIAD", questionCount = 3, correctCount = 2),
                AnsweredSessionDto(200, "ARCADE_GAME", "CHORD_TRIAD", questionCount = 1, correctCount = 0),
            ),
            dao.getSessionListFlow().first().toSet(),
        )
        assertEquals(listOf(2L, 4L), dao.getWrongAnswerListFlow().first().map { it.answeredAt }.sorted())
    }

    @Test
    fun 이어_맞힌_수는_고른_자리의_한_판_안에서만_센다() = runTest {
        val dao = db.earTrainingRecordDao()
        // O 는 맞힌 것, X 는 틀린 것이다.
        fun session(startedAt: Long, mode: String, results: String) = results.mapIndexed { index, result ->
            answered(at = startedAt + index + 1, session = startedAt, mode = mode, isCorrect = result == 'O')
        }
        dao.insertNewAnsweredQuestions(
            session(100, "ARCADE_MIX", "OXOOO") + session(200, "ARCADE_GAME", "OOX") + session(300, "LESSON", "OOOOO"),
        )

        assertEquals(3, dao.getLongestHitStreakFlow(listOf("ARCADE_MIX", "ARCADE_GAME")).first())
        assertEquals(5, dao.getLongestHitStreakFlow(listOf("LESSON")).first())
        assertEquals(null, dao.getLongestHitStreakFlow(listOf("REVIEW")).first())
    }

    @Test
    fun 직접_만든_연습은_과_없이_한_판으로_모이고_틀린_것은_오답노트에_들지_않는다() = runTest {
        val dao = db.earTrainingRecordDao()
        dao.insertNewAnsweredQuestions(
            listOf(
                answered(at = 1, session = 100, mode = "CUSTOM_PRACTICE", isCorrect = true, lesson = null),
                answered(at = 2, session = 100, mode = "CUSTOM_PRACTICE", isCorrect = false, lesson = null),
            ),
        )

        assertEquals(
            listOf(AnsweredSessionDto(100, "CUSTOM_PRACTICE", lesson = null, questionCount = 2, correctCount = 1)),
            dao.getSessionListFlow().first(),
        )
        assertEquals(emptyList<AnsweredQuestionEntity>(), dao.getWrongAnswerListFlow().first())
    }

    @Test
    fun 고른_답은_그때부터_하나를_고른_것만_읽는다() = runTest {
        val dao = db.earTrainingRecordDao()
        val filled = answered(at = 3, session = 100, mode = "LESSON", isCorrect = false).copy(choices = "")
        dao.insertNewAnsweredQuestions(
            listOf(
                answered(at = 1, session = 100, mode = "LESSON", isCorrect = true),
                answered(at = 2, session = 100, mode = "LESSON", isCorrect = true),
                filled,
                answered(at = 4, session = 100, mode = "LESSON", isCorrect = false),
            ),
        )

        assertEquals(listOf(2L, 4L), dao.getChoiceAnswerListFlow(since = 2).first().map { it.answeredAt }.sorted())
    }

    private fun answered(
        at: Long,
        session: Long,
        mode: String,
        isCorrect: Boolean,
        lesson: String? = "CHORD_TRIAD",
    ) = AnsweredQuestionEntity(
        answeredAt = at,
        sessionStartedAt = session,
        mode = mode,
        lesson = lesson,
        choices = "MAJOR,MINOR",
        answer = "MAJOR",
        chosen = if (isCorrect) "MAJOR" else "MINOR",
        elapsedMs = 1_000,
    )
}
