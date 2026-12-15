package com.kintmin.data.remote.client.youtube.transfer

import com.kintmin.data.remote.client.youtube.model.YoutubeAudioSourceDto
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.secret

/** 어느 클라이언트·경로가 통했는지. 유튜브가 막기 시작하면 이 로그의 분포가 먼저 바뀐다. */
internal fun AppLog.sendYoutubeRouteLog(source: YoutubeAudioSourceDto, youtubeUrl: String, isSecret: Boolean) {
    val route = source.hlsSegmentUrls?.let { "hls segments=${it.size}" } ?: "https filesize=${source.fileSize}"
    sendDebugLog(
        DebugLog(
            LogTag.DOWNLOAD,
            "route=$route client=${source.clientName} format=${source.formatId} duration=${source.durationSeconds} " +
                "source=${secret(youtubeUrl, isSecret)}",
        ),
    )
}
