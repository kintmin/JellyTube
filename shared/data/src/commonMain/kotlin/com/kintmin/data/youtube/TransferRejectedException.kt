package com.kintmin.data.youtube

/** 음원 주소가 HTTP 상태로 거부됐다. 문구는 [YoutubeDownloadError] 가 원인을 가리는 데 쓴다. */
internal class TransferRejectedException(val statusCode: Int) : Exception("음원 주소가 거부됐습니다 (HTTP $statusCode)") {
    /** 서명된 단기 주소가 상한 것이라 다시 추출하면 새 주소로 받을 수 있다. */
    val isWorthReextracting: Boolean get() = statusCode == 403 || statusCode == 404 || statusCode == 410
}

/**
 * 거부되면 한 번만 다시 추출하고, 이때는 HLS 를 먼저 고른다 — visionos 는 https 주소만 거부하는 경우가 있다.
 * 계속 거부되는 것은 주소가 상한 것이 아니라 그 영상을 받을 수 없는 것이다.
 */
internal suspend fun <T> withReextract(attempt: suspend (preferHls: Boolean) -> T): T =
    try {
        attempt(false)
    } catch (e: TransferRejectedException) {
        if (!e.isWorthReextracting) throw e
        attempt(true)
    }
