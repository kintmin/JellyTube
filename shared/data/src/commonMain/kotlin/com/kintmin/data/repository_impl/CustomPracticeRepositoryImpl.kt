package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.CustomPracticeDao
import com.kintmin.data.local_db.model.CustomPracticeEntity
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.repository.CustomPracticeRepository
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.domain.ear_training.rule.questionsAsking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class CustomPracticeRepositoryImpl(
    private val customPracticeDao: CustomPracticeDao,
) : CustomPracticeRepository {

    override suspend fun save(practice: CustomPractice): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching { customPracticeDao.upsert(practice.toEntity()) }
    }

    override suspend fun delete(createdAtMillis: Long): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching { customPracticeDao.deleteByCreatedAt(createdAtMillis) }
    }

    override fun getCustomPracticeListFlow(): Flow<List<CustomPractice>> = customPracticeDao.getListFlow()
        .map { entities -> entities.mapNotNull { it.toDomainOrNull() } }
        .flowOn(Dispatchers.IO)
}

/** 새 버전에서 만든 백업을 되돌리면 이 버전이 모르는 이름이 들어 있을 수 있다. */
private fun CustomPracticeEntity.toDomainOrNull(): CustomPractice? {
    val kind = SoundKind.entries.find { it.name == soundKind } ?: return null
    val questions = kind.questionsAsking(choices.split(","), EarTestLevel.entries.find { it.name == level }) ?: return null
    return CustomPractice(createdAt, name, questions, listenLimit, questionCount)
}

private fun CustomPractice.toEntity() = CustomPracticeEntity(
    createdAt = createdAtMillis,
    name = name,
    soundKind = checkNotNull(questions.soundKind) { "하나를 고르는 연습이 아니다: $questions" }.name,
    choices = questions.choiceNames.orEmpty().joinToString(","),
    level = (questions as? LessonQuestions.Intervals)?.level?.name,
    listenLimit = listenLimit,
    questionCount = questionCount,
)
