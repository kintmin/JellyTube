import XCTest
import shared
@testable import JellyTubeIos

final class YoutubeTransferBridgeImplTests: XCTestCase {

    private final class RecordingCallback: IosYoutubeTransferCallback {
        var events: [String] = []

        func onSuccess() { events.append("success") }

        func onRejected(statusCode: Int32) { events.append("rejected \(statusCode)") }

        func onFailure(message: String) { events.append("failure \(message)") }
    }

    func test_전송_결과를_Kotlin_이_가를_수_있는_모양으로_넘긴다() {
        let callback = RecordingCallback()

        YoutubeTransferBridgeImpl.report(nil, to: callback)
        YoutubeTransferBridgeImpl.report(YoutubeDownloadError.httpStatus(403), to: callback)
        YoutubeTransferBridgeImpl.report(YoutubeDownloadError.emptyBody, to: callback)

        XCTAssertEqual(callback.events, ["success", "rejected 403", "failure 받은 음원이 비어 있습니다"])
    }
}
