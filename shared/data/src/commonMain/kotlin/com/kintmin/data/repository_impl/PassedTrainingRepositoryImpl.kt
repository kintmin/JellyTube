package com.kintmin.data.repository_impl

import com.kintmin.data.local_db.dao.EarTrainingRecordDao
import com.kintmin.data.local_db.model.PassedTrainingEntity
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.PassedTraining
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.repository.PassedTrainingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class PassedTrainingRepositoryImpl(
    private val earTrainingRecordDao: EarTrainingRecordDao,
) : PassedTrainingRepository {

    override suspend fun insert(passedTraining: PassedTraining): Result<Unit> = withContext(Dispatchers.IO) {
        suspendRunCatching { earTrainingRecordDao.insertNewPassedTrainings(listOf(passedTraining.toEntity())) }
    }

    override fun getPassedTrainingListFlow(): Flow<List<PassedTraining>> = earTrainingRecordDao.getPassedTrainingListFlow()
        .map { entities -> entities.mapNotNull { it.toDomainOrNull() } }
        .flowOn(Dispatchers.IO)
}

/** 새 버전에서 만든 백업을 되돌리면 이 버전이 모르는 이름이 들어 있을 수 있다. */
private fun PassedTrainingEntity.toDomainOrNull(): PassedTraining? {
    val mode = EarTrainingMode.entries.find { it.name == mode } ?: return null
    val lesson = EarLesson.entries.find { it.name == lesson } ?: return null
    val task = TrainingTask.of(mode, lesson, choices.split(",")) ?: return null
    return PassedTraining(passedAt, task)
}

private fun PassedTraining.toEntity() = PassedTrainingEntity(
    passedAt = passedAtMillis,
    mode = task.mode.name,
    lesson = task.lesson.name,
    choices = (task as? TrainingTask.Pair)?.choices.orEmpty().joinToString(","),
)
