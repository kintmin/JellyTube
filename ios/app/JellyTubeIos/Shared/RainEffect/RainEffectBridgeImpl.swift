import UIKit
import shared

/// Kotlin 의 `IosRainEffectBridge` 를 Rust 렌더러(`jt_effect_*`)에 잇는다.
final class RainEffectBridgeImpl: IosRainEffectBridge {
    func create(
        listener: IosRainEffectListener,
        framesPerSecond: Int32,
        resolutionScale: Float,
        maxCoverSide: Int32
    ) -> IosRainEffectSurface {
        RainEffectView(
            listener: listener,
            framesPerSecond: Float(framesPerSecond),
            resolutionScale: CGFloat(resolutionScale),
            maxCoverSide: CGFloat(maxCoverSide)
        )
    }
}

/// 비 렌더러를 띄우는 뷰. 렌더러 호출은 전부 메인 스레드다 — 화면 갱신(CADisplayLink)이 메인 런루프에서 돈다.
/// 누르기는 Compose 가 받으므로 이 뷰는 터치를 받지 않는다.
final class RainEffectView: UIView, IosRainEffectSurface {

    private let listener: IosRainEffectListener
    private let framesPerSecond: Float
    private let resolutionScale: CGFloat
    private let maxCoverSide: CGFloat
    private var handle: UnsafeMutableRawPointer?
    private var displayLink: CADisplayLink?
    private var cover: DecodedCover?
    private var viewValues: [Float] = [1, 0.5, 0.5, 0, 0]
    private var glass: [Float] = []
    private var reportedUnavailable = false
    private var isReleased = false
    private let startTime = CACurrentMediaTime()

    init(listener: IosRainEffectListener, framesPerSecond: Float, resolutionScale: CGFloat, maxCoverSide: CGFloat) {
        self.listener = listener
        self.framesPerSecond = framesPerSecond
        self.resolutionScale = resolutionScale
        self.maxCoverSide = maxCoverSide
        super.init(frame: .zero)
        isUserInteractionEnabled = false
    }

    required init?(coder: NSCoder) {
        fatalError("코드로만 만든다")
    }

    func effectView() -> UIView { self }

    func setCover(imagePath: String?, fallbackArgb: Int32) {
        let maxSide = maxCoverSide
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            let decoded = DecodedCover(path: imagePath, fallbackArgb: UInt32(bitPattern: fallbackArgb), maxSide: maxSide)
            DispatchQueue.main.async {
                guard let self, !self.isReleased else { return }
                self.cover = decoded
                self.listener.onCoverAspect(aspect: Float(decoded.width) / Float(decoded.height))
                // 표지가 바뀌면 텍스처를 다시 만든다. 표지는 플레이리스트가 바뀔 때만 바뀐다.
                self.destroyRenderer()
                self.createRendererIfReady()
            }
        }
    }

    func setCoverTransform(zoom: Float, centerX: Float, centerY: Float, shiftX: Float, shiftY: Float) {
        viewValues = [zoom, centerX, centerY, shiftX, shiftY]
        if let handle { jt_effect_set_view(handle, zoom, centerX, centerY, shiftX, shiftY) }
    }

    func setGlass(values: [KotlinFloat]) {
        glass = values.map { $0.floatValue }
        if let handle { applyGlass(handle) }
    }

    func tearDownEffect() {
        isReleased = true
        stopLoop()
        destroyRenderer()
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        guard let size = pixelSize() else { return }
        if let handle {
            jt_effect_resize(handle, size.width, size.height)
        } else {
            createRendererIfReady()
        }
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        // 화면에서 내려가면 그리기를 멈춘다. 백그라운드에서도 창에서 떨어진다.
        if window == nil { stopLoop() } else if !isReleased { startLoop() }
    }

    private func pixelSize() -> (width: UInt32, height: UInt32)? {
        let scale = (window?.screen.scale ?? UIScreen.main.scale) * resolutionScale
        let width = UInt32(bounds.width * scale)
        let height = UInt32(bounds.height * scale)
        return width > 0 && height > 0 ? (width, height) : nil
    }

    private func createRendererIfReady() {
        guard !isReleased, handle == nil, let cover, let size = pixelSize() else { return }
        let created = cover.pixels.withUnsafeBufferPointer { buffer in
            jt_effect_create(
                Unmanaged.passUnretained(self).toOpaque(),
                size.width, size.height,
                buffer.baseAddress, buffer.count,
                UInt32(cover.width), UInt32(cover.height)
            )
        }
        guard let created else {
            reportUnavailable()
            return
        }
        handle = created
        jt_effect_set_view(created, viewValues[0], viewValues[1], viewValues[2], viewValues[3], viewValues[4])
        applyGlass(created)
    }

    private func applyGlass(_ handle: UnsafeMutableRawPointer) {
        glass.withUnsafeBufferPointer { jt_effect_set_glass(handle, $0.baseAddress, $0.count) }
    }

    private func destroyRenderer() {
        guard let handle else { return }
        jt_effect_destroy(handle)
        self.handle = nil
    }

    private func reportUnavailable() {
        guard !reportedUnavailable else { return }
        reportedUnavailable = true
        listener.onUnavailable()
    }

    private func startLoop() {
        guard displayLink == nil else { return }
        let link = CADisplayLink(target: self, selector: #selector(renderFrame))
        link.preferredFrameRateRange = CAFrameRateRange(minimum: framesPerSecond, maximum: framesPerSecond, preferred: framesPerSecond)
        link.add(to: .main, forMode: .common)
        displayLink = link
    }

    private func stopLoop() {
        displayLink?.invalidate()
        displayLink = nil
    }

    @objc private func renderFrame() {
        guard let handle else { return }
        jt_effect_render(handle, Float(CACurrentMediaTime() - startTime))
    }
}

/// 렌더러가 받는 RGBA 바이트. 표지가 없거나 읽지 못하면 바탕색 한 점이다 — 표지가 없어도 비는 내린다.
private struct DecodedCover {
    let pixels: [UInt8]
    let width: Int
    let height: Int

    init(path: String?, fallbackArgb: UInt32, maxSide: CGFloat) {
        if let path, let image = UIImage(contentsOfFile: path)?.cgImage, let decoded = Self.rgba(of: image, maxSide: maxSide) {
            self = decoded
        } else {
            pixels = [
                UInt8((fallbackArgb >> 16) & 0xFF),
                UInt8((fallbackArgb >> 8) & 0xFF),
                UInt8(fallbackArgb & 0xFF),
                0xFF,
            ]
            width = 1
            height = 1
        }
    }

    private init(pixels: [UInt8], width: Int, height: Int) {
        self.pixels = pixels
        self.width = width
        self.height = height
    }

    private static func rgba(of image: CGImage, maxSide: CGFloat) -> DecodedCover? {
        let longSide = CGFloat(max(image.width, image.height))
        let ratio = min(1, maxSide / longSide)
        let width = max(1, Int(CGFloat(image.width) * ratio))
        let height = max(1, Int(CGFloat(image.height) * ratio))
        var pixels = [UInt8](repeating: 0, count: width * height * 4)
        let drawn = pixels.withUnsafeMutableBytes { buffer -> Bool in
            guard let context = CGContext(
                data: buffer.baseAddress,
                width: width,
                height: height,
                bitsPerComponent: 8,
                bytesPerRow: width * 4,
                space: CGColorSpace(name: CGColorSpace.sRGB) ?? CGColorSpaceCreateDeviceRGB(),
                bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
            ) else { return false }
            context.draw(image, in: CGRect(x: 0, y: 0, width: width, height: height))
            return true
        }
        return drawn ? DecodedCover(pixels: pixels, width: width, height: height) : nil
    }
}
