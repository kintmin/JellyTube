import AVFoundation
import Accelerate
import shared

/// Kotlin 의 `IosPitchEstimatorBridge` 를 Rust(`jt_pitch_*`)에 잇는다. 부른 스레드에서 끝까지 돈다.
final class PitchEstimatorBridgeImpl: IosPitchEstimatorBridge {

    func estimatePitch(
        audioFilePath: String,
        modelPath: String,
        chunkSeconds: Int32,
        threshold: Float,
        listener: IosPitchEstimateListener
    ) -> IosPitchEstimateResult {
        let pcm: [Float]
        let sampleRate: Double
        do {
            (pcm, sampleRate) = try decodeMono(path: audioFilePath, listener: listener)
        } catch {
            return IosPitchEstimateResult(f0: nil, decodeFailed: true, message: "\(error)")
        }

        let context = ChunkContext(listener: listener)
        var out: UnsafeMutablePointer<Float>?
        var outLength = 0
        var error: UnsafeMutablePointer<CChar>?
        let succeeded = withExtendedLifetime(context) {
            pcm.withUnsafeBufferPointer { samples in
                jt_pitch_estimate(
                    modelPath, samples.baseAddress, samples.count, UInt32(sampleRate),
                    UInt32(chunkSeconds), threshold,
                    { rawContext, index, count in
                        let listener = Unmanaged<ChunkContext>.fromOpaque(rawContext!).takeUnretainedValue().listener
                        guard listener.shouldContinuePitch() else { return false }
                        listener.onPitchChunk(index: Int32(index), count: Int32(count))
                        return true
                    },
                    Unmanaged.passUnretained(context).toOpaque(),
                    &out, &outLength, &error
                )
            }
        }
        guard succeeded, let out else {
            let message = error.map { String(cString: $0) } ?? "음정을 읽지 못했습니다"
            jt_pitch_free_error(error)
            return IosPitchEstimateResult(f0: nil, decodeFailed: false, message: message)
        }
        let f0 = KotlinFloatArray(size: Int32(outLength))
        for i in 0..<outLength {
            f0.set(index: Int32(i), value: out[i])
        }
        jt_pitch_free_f0(out, outLength)
        return IosPitchEstimateResult(f0: f0, decodeFailed: false, message: nil)
    }

    /// 채널 평균으로 모노를 만든다 — Android 디코더와 같은 방식이어야 같은 곡의 음표가 기기마다 같다.
    private func decodeMono(path: String, listener: IosPitchEstimateListener) throws -> ([Float], Double) {
        let file = try AVAudioFile(
            forReading: URL(fileURLWithPath: path),
            commonFormat: .pcmFormatFloat32,
            interleaved: false
        )
        let format = file.processingFormat
        let channels = Int(format.channelCount)
        guard channels > 0, let buffer = AVAudioPCMBuffer(pcmFormat: format, frameCapacity: 1 << 16) else {
            throw PitchDecodeError.unsupportedFormat
        }
        var mono = [Float]()
        mono.reserveCapacity(Int(file.length))
        while file.framePosition < file.length {
            guard listener.shouldContinuePitch() else { throw PitchDecodeError.cancelled }
            try file.read(into: buffer)
            let frames = Int(buffer.frameLength)
            guard frames > 0, let data = buffer.floatChannelData else { break }
            let start = mono.count
            mono.append(contentsOf: UnsafeBufferPointer(start: data[0], count: frames))
            if channels > 1 {
                mono.withUnsafeMutableBufferPointer { all in
                    let target = all.baseAddress! + start
                    for channel in 1..<channels {
                        vDSP_vadd(target, 1, data[channel], 1, target, 1, vDSP_Length(frames))
                    }
                    var scale = 1 / Float(channels)
                    vDSP_vsmul(target, 1, &scale, target, 1, vDSP_Length(frames))
                }
            }
        }
        return (mono, format.sampleRate)
    }
}

/// C 콜백은 Swift 값을 붙잡을 수 없어 이 객체의 포인터를 넘긴다.
private final class ChunkContext {
    let listener: IosPitchEstimateListener

    init(listener: IosPitchEstimateListener) {
        self.listener = listener
    }
}

private enum PitchDecodeError: Error {
    case unsupportedFormat
    case cancelled
}
