package com.kintmin.domain.device_transfer.port

import com.kintmin.domain.device_transfer.model.MigrationExport
import com.kintmin.domain.device_transfer.model.MigrationFile

/** 받는 기기가 보낸 이전 요청의 처리. 보내는 서버는 전송·인가만 맡고 처리는 여기로 넘긴다. */
interface MigrationSendHandler {
    suspend fun export(): Result<MigrationExport>

    suspend fun resolveFilePath(file: MigrationFile): Result<String>
}
