package com.kintmin.domain.listening_mode.model

/** 감상모드가 보이는 동안만 남는다. 다음 실행에서 남아 있으면 그 사이에 앱이나 기기가 죽은 것이다. */
data class ListeningModeSession(
    val bootId: String?,
    val startedAtMillis: Long,
)
