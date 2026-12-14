package com.kintmin.domain.step

import kotlinx.coroutines.sync.Mutex

/**
 * 이번 프로세스에서 slot행으로 쓴 행의 시각. 걸음을 세는 쪽이 하나를 들고 slot행 쓰기에 넘긴다.
 *
 * DB 에 두지 않는다 — 프로세스가 바뀌면 이전 slot행은 모두 고정돼야 하므로(재부팅 전 마지막 값) 메모리가 비는 것이 맞다.
 */
class SlotRowMark {

    internal val mutex = Mutex()

    internal var liveRowMillis: Long? = null

    /** 다음 slot행을 새 행으로 시작한다. 고정행을 넣은 뒤 부른다. */
    fun split() {
        liveRowMillis = null
    }
}
