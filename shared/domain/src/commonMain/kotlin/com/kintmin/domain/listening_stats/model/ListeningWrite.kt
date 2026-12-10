package com.kintmin.domain.listening_stats.model

/** 듣기 판정이 내놓는 저장 명령. [sessionId] 는 판정기 안에서만 통하는 번호다. */
sealed interface ListeningWrite {
    val sessionId: Long

    data class Insert(
        override val sessionId: Long,
        val startedAtMillis: Long,
        val audioMediaId: Int,
        val playlistId: Int?,
        val listenedMillis: Long,
        val startReason: ListenStartReason,
    ) : ListeningWrite

    /** [listenedMillis] 는 더할 값이 아니라 그 듣기의 누적값이다. 같은 명령이 두 번 적용돼도 어긋나지 않는다. */
    data class Update(
        override val sessionId: Long,
        val listenedMillis: Long,
    ) : ListeningWrite
}
