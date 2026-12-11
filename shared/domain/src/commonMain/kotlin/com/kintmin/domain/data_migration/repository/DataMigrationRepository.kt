package com.kintmin.domain.data_migration.repository

import com.kintmin.domain.data_migration.model.MigrationApplyResult
import com.kintmin.domain.data_migration.model.MigrationEndpoint
import com.kintmin.domain.data_migration.model.MigrationExport
import com.kintmin.domain.data_migration.model.MigrationFile
import com.kintmin.domain.data_migration.model.MigrationFileEntry
import com.kintmin.domain.data_migration.model.MigrationPlan
import com.kintmin.domain.data_migration.model.MigrationScope
import com.kintmin.domain.data_migration.model.MigrationSnapshot
import com.kintmin.domain.data_migration.model.MigrationStagingArea
import com.kintmin.domain.data_migration.model.MigrationSummary

interface DataMigrationRepository {

    // 보내는 기기

    suspend fun exportData(scope: MigrationScope): Result<MigrationExport>

    fun resolveFilePath(file: MigrationFile): Result<String>

    /** 보낼 파일을 읽을 위치. 그 자리에서 읽는 곡의 음원은 앱 폴더가 아니라 content URI 다. */
    suspend fun resolveSendFilePath(file: MigrationFile): Result<String>

    // 받는 기기

    suspend fun fetchSnapshot(): Result<MigrationSnapshot>

    /** 이 기기의 플레이어가 열 수 있는 음원 파일인지. 확장자가 내용과 맞다는 전제다. */
    fun isPlayableAudioFile(fileName: String): Boolean

    /** 토큰을 돌려준다. */
    suspend fun pair(endpoint: MigrationEndpoint, code: String): Result<String>

    suspend fun fetchRemoteExport(endpoint: MigrationEndpoint, token: String): Result<MigrationExport>

    /** 임시 공간에 받아 둔다. 같은 크기로 이미 받아 둔 파일은 다시 받지 않는다. [onReceived] 는 이번에 받은 바이트 수다. */
    suspend fun stageFile(
        area: MigrationStagingArea,
        endpoint: MigrationEndpoint,
        token: String,
        entry: MigrationFileEntry,
        onReceived: (Long) -> Unit,
    ): Result<Unit>

    /** 받아 둔 파일을 제자리로 옮기고 DB 에 한 트랜잭션으로 반영한다. DB 반영이 실패하면 옮긴 파일을 지운다. */
    suspend fun applyPlan(area: MigrationStagingArea, plan: MigrationPlan): Result<MigrationApplyResult>

    /** 이 기기에서 만든 파일을 임시 공간으로 옮긴다. [fileFullPath] 는 호출 뒤 다시 읽지 않는다. */
    suspend fun stageLocalFile(area: MigrationStagingArea, fileFullPath: String, file: MigrationFile): Result<Unit>

    suspend fun stageText(area: MigrationStagingArea, file: MigrationFile, text: String): Result<Unit>

    /** 다 받아 둔 파일만. 받다 끊긴 파일은 들어가지 않는다. */
    suspend fun fetchStagedFiles(area: MigrationStagingArea): Result<Set<MigrationFile>>

    suspend fun clearStaging(area: MigrationStagingArea): Result<Unit>

    /**
     * [area] 에 [idleSinceMillis] 뒤에 손댄 파일이 하나도 없으면 비운다. 나이를 읽어 가서
     * 지우기를 따로 부르지 않는 것은, 그 사이에 새로 받아 둔 파일을 지우지 않기 위함이다.
     *
     * 영역이 아닌 옛 자리는 아무도 읽지 않으므로 [area] 와 무관하게 함께 비운다.
     */
    suspend fun clearStaleStaging(area: MigrationStagingArea, idleSinceMillis: Long): Result<Unit>

    /** 보내는 기기에 끝났다고 알린다. 보내는 기기는 이걸 받아야 화면을 떠나도 된다고 안내한다. */
    suspend fun notifyFinished(endpoint: MigrationEndpoint, token: String, summary: MigrationSummary): Result<Unit>

    /** 보내는 기기에 받지 않기로 했다고 알린다. 보내는 기기는 같은 코드로 다시 페어링을 기다린다. */
    suspend fun notifyDeclined(endpoint: MigrationEndpoint, token: String): Result<Unit>
}
