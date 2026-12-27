package com.kintmin.domain.device_transfer.repository

import com.kintmin.domain.device_transfer.model.MigrationApplyResult
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationDeviceAudioMatch
import com.kintmin.domain.device_transfer.model.MigrationEndpoint
import com.kintmin.domain.device_transfer.model.MigrationExport
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileEntry
import com.kintmin.domain.device_transfer.model.MigrationPlan
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationStagingArea
import com.kintmin.domain.device_transfer.model.MigrationSummary

interface DataMigrationRepository {

    suspend fun exportData(scope: MigrationScope): Result<MigrationExport>

    suspend fun resolveFilePath(file: MigrationFile): Result<String>

    suspend fun fetchSnapshot(): Result<MigrationSnapshot>

    fun isPlayableAudioFile(fileName: String): Boolean

    suspend fun pair(endpoint: MigrationEndpoint, code: String): Result<String>

    suspend fun fetchRemoteExport(endpoint: MigrationEndpoint, token: String): Result<MigrationExport>

    suspend fun stageFile(
        area: MigrationStagingArea,
        endpoint: MigrationEndpoint,
        token: String,
        entry: MigrationFileEntry,
        onReceived: (Long) -> Unit,
    ): Result<Unit>

    suspend fun applyPlan(area: MigrationStagingArea, plan: MigrationPlan): Result<MigrationApplyResult>

    suspend fun stageLocalFile(area: MigrationStagingArea, fileFullPath: String, file: MigrationFile): Result<Unit>

    suspend fun matchDeviceAudio(area: MigrationStagingArea, deviceAudio: MigrationAudioFile.Device): Result<MigrationDeviceAudioMatch?>

    /** 기기 원본을 읽지 못하면 실패한다. */
    suspend fun computeDeviceAudioSha256(uri: String): Result<String>

    suspend fun stageText(area: MigrationStagingArea, file: MigrationFile, text: String): Result<Unit>

    suspend fun fetchStagedFiles(area: MigrationStagingArea): Result<Set<MigrationFile>>

    suspend fun clearStaging(area: MigrationStagingArea): Result<Unit>

    suspend fun clearStaleStaging(area: MigrationStagingArea, idleSinceMillis: Long): Result<Unit>

    suspend fun notifyFinished(endpoint: MigrationEndpoint, token: String, summary: MigrationSummary): Result<Unit>

    suspend fun notifyDeclined(endpoint: MigrationEndpoint, token: String): Result<Unit>
}
