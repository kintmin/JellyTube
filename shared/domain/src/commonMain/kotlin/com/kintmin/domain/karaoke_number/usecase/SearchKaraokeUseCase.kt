package com.kintmin.domain.karaoke_number.usecase

import com.kintmin.domain.karaoke_number.model.KaraokeSong
import com.kintmin.domain.karaoke_number.repository.KaraokeNumberRepository
import com.kintmin.log.AppLog
import com.kintmin.log.model.DebugLog

class SearchKaraokeUseCase(
    private val karaokeNumberRepository: KaraokeNumberRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(title: String): Result<List<KaraokeSong>> =
        karaokeNumberRepository.searchBySongTitle(title)
            // 화면 진입과 검색마다 불린다. 끊긴 망에서 Issue 가 쌓이므로 디버그로 남긴다. 예외 메시지는 곡 제목이 든 주소를 담아 싣지 않는다.
            .onFailure { appLog.sendDebugLog(DebugLog("SearchKaraokeUseCase", "노래방 검색 실패: ${it::class.simpleName}")) }
}
