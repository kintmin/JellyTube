package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.device_transfer.model.MigrationStagingArea
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import kotlin.time.Duration.Companion.days

/**
 * 멈춘 복원이 받아 둔 곡은 이어 받으려고 남기지만, 돌아오지 않는 사용자의 기기에서는 라이브러리에
 * 보이지도, 지울 수도 없는 수 GB 가 된다.
 *
 * 기기 간 받기는 화면을 나갈 때 비우는 주인이 따로 있고, 나이로 비우면 그 전송이 도는지 알 길이
 * 없어 받던 것을 지울 수 있다. 영역을 더하면 그 영역의 주인을 먼저 정한다.
 */
class ClearStaleMigrationStagingUseCase constructor(
    private val dataMigrationRepository: DataMigrationRepository,
) {
    suspend operator fun invoke(nowMillis: Long): Result<Unit> =
        dataMigrationRepository.clearStaleStaging(MigrationStagingArea.RESTORE, nowMillis - IDLE.inWholeMilliseconds)

    private companion object {
        /** 요금제나 연결 때문에 복원을 미룬 사용자가 돌아오기에 넉넉한 기간. */
        val IDLE = 7.days
    }
}
