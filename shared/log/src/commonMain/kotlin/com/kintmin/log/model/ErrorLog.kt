package com.kintmin.log.model

/**
 * 수집기에 Issue 로 올라간다. 예외가 있으면 넘겨야 스택이 남는다.
 *
 * 예외가 없으면 수집기가 [message] 문자열로 묶는다. 곡 id·개수처럼 건마다 다른 값은 [extras] 로 보낸다.
 */
class ErrorLog(
    val tag: String,
    val message: String,
    val throwable: Throwable? = null,
    val extras: Map<String, String> = emptyMap(),
)
