package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.AnsweredQuestionDao
import com.kintmin.data.local_db.model.AnsweredQuestionEntity
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.ear_training.model.AnsweredQuestion
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

internal class AnsweredQuestionRepositoryImpl(
    private val answeredQuestionDao: AnsweredQuestionDao,
) : AnsweredQuestionRepository {

    override suspend fun insert(question: AnsweredQuestion): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching { answeredQuestionDao.insertAllIgnoringExisting(listOf(question.toEntity())) }
    }
}

private fun AnsweredQuestion.toEntity() = AnsweredQuestionEntity(
    answeredAt = answeredAtMillis,
    sessionStartedAt = sessionStartedAtMillis,
    mode = mode.name,
    lesson = lesson.name,
    choices = choices.joinToString(","),
    answer = answer,
    chosen = chosen,
    elapsedMs = elapsedMillis,
)
