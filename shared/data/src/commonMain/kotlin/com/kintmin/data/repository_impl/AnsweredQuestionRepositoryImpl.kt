package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.AnsweredQuestionDao
import com.kintmin.data.local_db.model.AnsweredQuestionEntity
import com.kintmin.data.local_db.model.AnsweredSessionDto
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.ear_training.model.AnsweredQuestion
import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class AnsweredQuestionRepositoryImpl(
    private val answeredQuestionDao: AnsweredQuestionDao,
) : AnsweredQuestionRepository {

    override suspend fun insert(question: AnsweredQuestion): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching { answeredQuestionDao.insertAllIgnoringExisting(listOf(question.toEntity())) }
    }

    override fun getAnsweredSessionListFlow(): Flow<List<AnsweredSession>> = answeredQuestionDao.getSessionListFlow()
        .map { sessions -> sessions.mapNotNull { it.toDomainOrNull() } }
        .flowOn(Dispatchers.IO)
}

/** 새 버전에서 만든 백업을 되돌리면 이 버전이 모르는 이름이 들어 있을 수 있다. */
private fun AnsweredSessionDto.toDomainOrNull(): AnsweredSession? {
    val mode = EarTrainingMode.entries.find { it.name == mode } ?: return null
    val lesson = EarLesson.entries.find { it.name == lesson } ?: return null
    return AnsweredSession(mode, lesson, correctCount)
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
