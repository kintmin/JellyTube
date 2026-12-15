package com.kintmin.domain.pc_share.usecase

import com.kintmin.domain.pc_share.repository.PcFileShareServerRepository

class StopPcFileShareServerUseCase(
    private val repository: PcFileShareServerRepository,
) {
    operator fun invoke() = repository.stop()
}
