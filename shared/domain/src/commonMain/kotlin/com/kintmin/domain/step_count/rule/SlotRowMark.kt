package com.kintmin.domain.step_count.rule

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 이번 프로세스에서 slot행으로 쓴 행의 시각. 걸음을 세는 쪽이 하나를 들고 slot행 쓰기에 넘긴다.
 *
 * DB 에 두지 않는다 — 프로세스가 바뀌면 이전 slot행은 모두 고정돼야 하므로(재부팅 전 마지막 값) 메모리가 비는 것이 맞다.
 */
class SlotRowMark {

    private val mutex = Mutex()

    private var liveRowMillis: Long? = null

    /** 고정행을 쓰고 slot행을 끊는다. 그 사이에 slot행 쓰기가 끼지 않는다. */
    suspend fun fix(block: suspend () -> Unit = {}) = mutex.withLock {
        block()
        liveRowMillis = null
    }

    internal suspend fun write(millis: Long, block: suspend (previousMillis: Long?) -> Result<Unit>): Result<Unit> =
        mutex.withLock {
            block(liveRowMillis).onSuccess { liveRowMillis = millis }
        }
}
