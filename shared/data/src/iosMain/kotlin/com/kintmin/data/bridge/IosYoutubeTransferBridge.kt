package com.kintmin.data.bridge

import com.kintmin.data.remote.client.youtube.transfer.YoutubeDownloadDto

/** background `URLSession` 전송. 전송은 OS 데몬이 하므로 앱이 내려가 있어도 이어진다. */
interface IosYoutubeTransferBridge {
    /** 지난 생애에 이미 끝난 전송이면 그 결과. 한 번 꺼내면 지워진다. */
    fun consumeCompleted(sourceUrl: String): YoutubeDownloadDto?

    /**
     * 앱이 내려가 있는 사이에 끝난 전송의 원본 주소.
     *
     * 그때는 등록해 줄 코루틴이 없어 파일만 자리에 놓여 있는데, 앱이 다시 뜰 때 이 목록으로 같은 주소를
     * 한 번 더 태우면 전송 없이 등록까지 이어진다.
     */
    fun takeFinishedDownloadUrls(): List<String>

    /** 추출도 앱 프로세스에서 돈다. 전송이 등록될 때까지 앱이 내려가도 멈추지 않게 실행 유예를 잡는다. */
    fun beginExtraction()

    fun endExtraction()

    /** 등록만 하고 바로 돌아온다. 결과는 [callback] 으로 온다. */
    fun startTransfer(request: IosYoutubeTransferRequest, callback: IosYoutubeTransferCallback)
}

class IosYoutubeTransferRequest(
    val sourceUrl: String,
    val url: String,
    val headers: Map<String, String>,
    /** 크기를 미리 알면 구간 전부를 앱이 떠 있는 동안 등록할 수 있다. */
    val totalBytes: Long?,
    /** null 이면 [url] 하나를 구간으로 나눠 받는다. */
    val segmentUrls: List<String>?,
    val destinationPath: String,
    val result: YoutubeDownloadDto,
    val isSecret: Boolean,
)

interface IosYoutubeTransferCallback {
    fun onSuccess()

    fun onRejected(statusCode: Int)

    fun onFailure(message: String)
}
