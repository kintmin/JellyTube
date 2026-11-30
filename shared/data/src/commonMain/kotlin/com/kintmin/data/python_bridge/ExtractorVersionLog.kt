package com.kintmin.data.python_bridge

import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/** [PythonExecutor] 구현이 양쪽 앱 모듈에 갈려 있어 둘이 모두 보는 자리가 여기뿐이다. */
fun AppLog.sendExtractorVersionLog(version: String) =
    sendDebugLog(DebugLog(LogTag.DOWNLOAD, "추출기 버전: yt-dlp $version"))

fun AppLog.sendExtractorVersionReadFailedLog(reason: String?) =
    sendDebugLog(DebugLog(LogTag.DOWNLOAD, "추출기 버전을 읽지 못함: $reason"))

/** 첫 호출자 하나만 true 를 받는다. 병렬 다운로드의 나머지는 기다리지 않고 바로 false 다. */
class ExtractorVersionLogGate {
    private val lock = SynchronizedObject()
    private var claimed = false

    fun claim(): Boolean = synchronized(lock) {
        val isFirst = !claimed
        claimed = true
        isFirst
    }
}
