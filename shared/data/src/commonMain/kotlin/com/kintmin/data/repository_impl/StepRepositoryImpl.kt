package com.kintmin.data.repository_impl

import com.kintmin.data.local_datastore.DatastoreUtil
import com.kintmin.data.local_datastore.PreferencesKey
import com.kintmin.data.local_db.dao.StepDao
import com.kintmin.data.local_db.model.StepEntity
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.extension.parseBasicIsoDate
import com.kintmin.domain.extension.startOfDayMillis
import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.domain.step.model.StepData
import com.kintmin.domain.step.repository.StepRepository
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

    override fun getLastStepSensorForToday(today: String): Flow<LastStepSensor?> {
        return datastoreUtil.getSnapshot {
            val sensor = it[PreferencesKey.LastStepSensor.key]
            val date = it[PreferencesKey.LastStepSensorDate.key]
            if (date == today && sensor != null) {
                LastStepSensor(sensor, it[PreferencesKey.LastStepSensorSavedMillis.key], it[PreferencesKey.LastStepSensorBootId.key])
            } else {
                null
            }
        }
    }

    override fun getLastStepSensorDate(): Flow<String?> {
        return datastoreUtil.getData(PreferencesKey.LastStepSensorDate)
    }

    override fun getAccelerateStep(): Flow<Int?> {
        return datastoreUtil.getData(PreferencesKey.AccelerateStep)
    }

    override suspend fun updateLastStepSensor(newSensor: Long): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.LastStepSensor, newSensor)
    }

    override suspend fun updateLastStepSensorDate(date: String): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.LastStepSensorDate, date)
    }

    override suspend fun updateLastStepSensorAt(
        stepSensor: Long,
        date: String,
        savedAtMillis: Long,
        bootId: String?,
    ): Result<Unit> {
        return datastoreUtil.edit {
            it[PreferencesKey.LastStepSensor.key] = stepSensor
            it[PreferencesKey.LastStepSensorDate.key] = date
            it[PreferencesKey.LastStepSensorSavedMillis.key] = savedAtMillis
            if (bootId == null) it.remove(PreferencesKey.LastStepSensorBootId.key) else it[PreferencesKey.LastStepSensorBootId.key] = bootId
        }
    }

    override suspend fun updateAccelerateStep(newStep: Int): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.AccelerateStep, newStep)
    }

    override fun getStepDeviceId(): Flow<String?> {
        return datastoreUtil.getData(PreferencesKey.StepDeviceId)
    }

    override suspend fun updateStepDeviceId(deviceId: String): Result<Unit> {
        return datastoreUtil.updateData(PreferencesKey.StepDeviceId, deviceId)
    }

    override suspend fun clearStepDataForDevice(deviceId: String): Result<Unit> {
        return suspendRunCatching {
            withContext(Dispatchers.IO) { stepDao.deleteAll() }
            datastoreUtil.edit {
                it.remove(PreferencesKey.LastStepSensor.key)
                it.remove(PreferencesKey.LastStepSensorDate.key)
                it.remove(PreferencesKey.LastStepSensorSavedMillis.key)
                it.remove(PreferencesKey.LastStepSensorBootId.key)
                it[PreferencesKey.StepDeviceId.key] = deviceId
            }.getOrThrow()
        }
    }

    override suspend fun insertStepSensor(rawCreatedTime: Long, stepSensor: Long): Result<Unit> {
        return withContext(Dispatchers.IO) {
            suspendRunCatching {
                stepDao.insert(
                    StepEntity(
                        rawCreatedTime = rawCreatedTime,
                        stepSensor = stepSensor,
                    )
                )
            }
        }
    }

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
                    entities = stepDataList.map {
                        StepEntity(rawCreatedTime = it.rawCreatedTime, stepSensor = it.stepSensor)
                    },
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
}
