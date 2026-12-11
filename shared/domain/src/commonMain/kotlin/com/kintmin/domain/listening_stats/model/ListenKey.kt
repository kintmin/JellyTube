package com.kintmin.domain.listening_stats.model

/** 적어 둔 듣기 기록 하나를 다시 가리키는 값. 들은 시간을 고쳐 적을 때 쓴다. */
data class ListenKey(
    val id: Long,
    val startedAtMillis: Long,
)
