import Foundation
import shared

/// 추출과 재추출은 Kotlin 이 한다. 여기서는 받은 주소를 background `URLSession` 에 넘기기만 한다.
final class YoutubeTransferBridgeImpl: IosYoutubeTransferBridge {

    func consumeCompleted(sourceUrl: String) -> YoutubeDownloadDto? {
        YoutubeDownloader.shared.consumeCompleted(sourceUrl: sourceUrl)?.toDto()
    }

    func takeFinishedDownloadUrls() -> [String] {
        YoutubeDownloader.shared.finishedSourceUrls()
    }

    func beginExtraction() {
        YoutubeDownloader.shared.beginExtraction()
    }

    func endExtraction() {
        YoutubeDownloader.shared.endExtraction()
    }

    func startTransfer(request: IosYoutubeTransferRequest, callback: IosYoutubeTransferCallback) {
        let completion: (Error?) -> Void = { Self.report($0, to: callback) }
        guard let remoteUrl = URL(string: request.url) else {
            completion(URLError(.badURL))
            return
        }
        let source = YoutubeAudioSource(request: request)

        if let segmentUrls = request.segmentUrls {
            YoutubeDownloader.shared.downloadSegments(
                playlistUrl: remoteUrl,
                segmentUrls: segmentUrls,
                headers: request.headers,
                source: source,
                completion: completion
            )
        } else {
            YoutubeDownloader.shared.download(
                from: remoteUrl,
                headers: request.headers,
                totalBytes: request.totalBytes?.int64Value,
                source: source,
                completion: completion
            )
        }
    }

    /// 거부는 상태 코드로 넘겨야 Kotlin 이 다시 추출할지 정한다.
    static func report(_ error: Error?, to callback: IosYoutubeTransferCallback) {
        guard let error else {
            callback.onSuccess()
            return
        }
        if case .httpStatus(let code) = error as? YoutubeDownloadError {
            callback.onRejected(statusCode: Int32(code))
        } else {
            callback.onFailure(message: error.localizedDescription)
        }
    }
}

private extension YoutubeAudioSource {
    init(request: IosYoutubeTransferRequest) {
        let result = request.result
        self.init(
            sourceUrl: request.sourceUrl,
            destinationPath: request.destinationPath,
            fileNameWithExt: result.audioFileNameWithExt,
            title: result.title,
            thumbnailUrl: result.thumbnailDownloadUrl,
            duration: result.duration,
            uploader: result.uploader,
            // Kotlin 의 `description` 은 NSObject 와 겹쳐 `description_` 으로 나온다.
            description: result.description_,
            isSecret: request.isSecret
        )
    }

    func toDto() -> YoutubeDownloadDto {
        YoutubeDownloadDto(
            title: title,
            thumbnailDownloadUrl: thumbnailUrl,
            duration: duration,
            uploader: uploader,
            description: description,
            audioFileNameWithExt: fileNameWithExt
        )
    }
}
