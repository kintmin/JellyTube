package com.kintmin.data.remote.client.youtube.transfer

/** 유튜브 전송의 구간·조각 하나를 같은 주소로 다시 받을지. 주소가 상한 403·404·410 은 재추출이 맡는다. */
object TransferRetryPlan {

    private val DELAY_SECONDS = listOf(1.0, 3.0)

    fun isTransient(statusCode: Int): Boolean = statusCode == 429 || statusCode in 500..599

    /** [attempt] 번째(1부터) 재시도 전에 기다릴 초. 한도를 넘으면 null. */
    fun delaySeconds(attempt: Int): Double? = DELAY_SECONDS.getOrNull(attempt - 1)

    /** 연결 끊김·시간 초과. 진척 없이 [attempt] 번째(1부터) 다시 받기 전에 기다릴 초. yt-dlp `retries` 의 10번까지. */
    fun networkDelaySeconds(attempt: Int): Double? = if (attempt <= NETWORK_RETRIES) NETWORK_DELAY_SECONDS else null

    private const val NETWORK_RETRIES = 10
    private const val NETWORK_DELAY_SECONDS = 1.0
}
