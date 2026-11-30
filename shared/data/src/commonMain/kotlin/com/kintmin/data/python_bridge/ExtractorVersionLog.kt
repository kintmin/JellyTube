package com.kintmin.data.python_bridge

import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog

/** [PythonExecutor] 구현이 양쪽 앱 모듈에 갈려 있어 둘이 모두 보는 자리가 여기뿐이다. */
fun AppLog.sendExtractorVersionLog(version: String) =
    sendDebugLog(DebugLog(LogTag.DOWNLOAD, "추출기 버전: yt-dlp $version"))
