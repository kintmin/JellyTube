package com.kintmin.domain.backup.model

enum class BackupOutcome {
    WRITTEN,

    /** 음원도 뮤직랩 기록도 없으면 쓰지 않는다. 쓰면 이 설치가 백업한 것으로 쳐져 복원할 때 옛 설치 값을 이어받지 못한다. */
    SKIPPED_EMPTY,
}
