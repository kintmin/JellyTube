package com.kintmin.data.repository_impl

import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.data.local_db.dao.StepDao
import com.kintmin.data.local_db.model.StepEntity
import com.kintmin.domain.common.parseBasicIsoDate
import com.kintmin.domain.common.startOfDayMillis
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.step_count.model.StepData
import com.kintmin.domain.step_count.repository.StepRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus

class StepRepositoryImpl constructor(
    private val stepDao: StepDao,
    private val datastoreUtil: DatastoreUtil,
) : StepRepository {

    override fun getAccelerateStep(): Flow<Int?> {
        return datastoreUtil.getData(PreferencesKey.AccelerateStep)
    }

    override suspend fun updateAccelerateStep(newStep: Int): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.AccelerateStep, newStep)
    }

    override suspend fun insertStepSensor(stepData: StepData): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching { stepDao.insert(stepData.toEntity()) }
        }
    }

    override suspend fun replaceStepRow(oldRawCreatedTime: Long, stepData: StepData): Result<Unit> =
        suspendRunCatching { stepDao.replaceRow(oldRawCreatedTime, stepData.toEntity()) }

    override suspend fun getLastStepDataSince(startMillis: Long): Result<StepData?> =
        suspendRunCatching { stepDao.getLastSince(startMillis)?.toStepData() }

    /** 구간은 양끝을 포함한다. */
    override suspend fun replaceStepSensors(
        startMillis: Long,
        endMillis: Long,
        stepDataList: List<StepData>,
    ): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                stepDao.replaceBetween(
                    startUtc = startMillis,
                    endUtc = endMillis,
                    entities = stepDataList.map { it.toEntity() },
                )
            }
        }
    }

    override suspend fun getStepDataListByDate(date: String): Result<List<StepData>> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                val (start, end) = dateToRangeMillis(date)
                stepDao.getEntitiesBetween(
                    startUtc = start,
                    endUtc = end,
                ).map { it.toStepData() }
            }
        }
    }

    override fun getStepDataListByDateFlow(date: String): Flow<List<StepData>> {
        val (start, end) = dateToRangeMillis(date)
        return stepDao.getEntitiesBetweenFlow(start, end)
            .map { entities -> entities.map { it.toStepData() } }
            .flowOn(Dispatchers.IO)
    }

    override fun getStepDataListInRangeFlow(startMillis: Long, endMillis: Long): Flow<List<StepData>> {
        return stepDao.getEntitiesBetweenFlow(startMillis, endMillis)
            .map { entities -> entities.map { it.toStepData() } }
            .flowOn(Dispatchers.IO)
    }

    private fun dateToRangeMillis(date: String): Pair<Long, Long> {
        val timeZone = TimeZone.currentSystemDefault()
        val targetDate = date.parseBasicIsoDate()
        val start = targetDate.startOfDayMillis(timeZone)
        val end = targetDate.plus(1, DateTimeUnit.DAY).startOfDayMillis(timeZone)
        return start to end
    }

    private fun StepEntity.toStepData() = StepData(
        rawCreatedTime = rawCreatedTime,
        stepSensor = stepSensor,
    )

    private fun StepData.toEntity() = StepEntity(
        rawCreatedTime = rawCreatedTime,
        stepSensor = stepSensor,
    )

    override fun getIsStepEnabledFlow(): Flow<Boolean> {
        return datastoreUtil.getData(PreferencesKey.IsStepEnabled).map {
            it ?: false
        }
    }

    override suspend fun updateIsStepEnabled(value: Boolean): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.IsStepEnabled, value)
    }
}
