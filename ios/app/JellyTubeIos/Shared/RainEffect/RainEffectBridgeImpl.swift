import UIKit
import shared

/// Kotlin 의 `IosRainEffectBridge` 를 Rust 렌더러(`jt_effect_*`)에 잇는다.
final class RainEffectBridgeImpl: IosRainEffectBridge {
    func create(
        listener: IosRainEffectListener,
        framesPerSecond: Int32,
        resolutionScale: Float,
        maxCoverSide: Int32,
        isFront: Bool
    ) -> IosRainEffectSurface {
        RainEffectView(
            listener: listener,
            framesPerSecond: Float(framesPerSecond),
            resolutionScale: CGFloat(resolutionScale),
            maxCoverSide: CGFloat(maxCoverSide),
            isFront: isFront
        )
    }
}

/// 두 층이 같은 시각으로 그려야 흔들림이 맞는다. 기준은 첫 층이 창에 붙을 때 잡고 모든 층이 떨어지면 버린다 —
/// 앱 수명 전체에 하나로 두면 렌더러에 넘기는 Float 시각이 커져 정밀도를 잃는다. 메인 스레드에서만 쓴다.
private enum EffectClock {
    private static var attached = 0
    private(set) static var startTime = CACurrentMediaTime()

    static func attach() {
        if attached == 0 { startTime = CACurrentMediaTime() }
        attached += 1
    }

    static func detach() {
        attached -= 1
    }
}

/// 이펙트 렌더러를 띄우는 뷰. 렌더러 호출은 전부 메인 스레드다 — 화면 갱신(CADisplayLink)이 메인 런루프에서 돈다.
/// 누르기는 Compose 가 받으므로 이 뷰는 터치를 받지 않는다. 움직일 것이 없으면 값이 바뀔 때만 한 장 그린다.
final class RainEffectView: UIView, IosRainEffectSurface {

    private let listener: IosRainEffectListener
    private var framesPerSecond: Float
    private let resolutionScale: CGFloat
    private let maxCoverSide: CGFloat
    private let isFront: Bool
    private var handle: UnsafeMutableRawPointer?
    private var displayLink: CADisplayLink?
    private var cover: DecodedCover?
    private var viewValues: [Float] = [1, 0.5, 0.5, 0, 0]
    private var glass: [Float] = []
    private var effects: (weather: Int32, screen: Int32, camera: Int32, cameraPaused: Bool) = (0, 0, 0, false)
    private var animates = false
    private var glitch: [Float] = [0, 0, 0, 0, 0, 0]
    private var reportedUnavailable = false
    private var isReleased = false
    private var isAttached = false

    init(listener: IosRainEffectListener, framesPerSecond: Float, resolutionScale: CGFloat, maxCoverSide: CGFloat, isFront: Bool) {
        self.listener = listener
        self.framesPerSecond = framesPerSecond
        self.resolutionScale = resolutionScale
        self.maxCoverSide = maxCoverSide
        self.isFront = isFront
        super.init(frame: .zero)
        isUserInteractionEnabled = false
        if isFront {
            // 글씨 앞의 층은 투명한 곳으로 아래가 비쳐야 한다.
            isOpaque = false
            backgroundColor = .clear
        }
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
        let values = [zoom, centerX, centerY, shiftX, shiftY]
        guard values != viewValues else { return }
        viewValues = values
        if let handle { jt_effect_set_view(handle, zoom, centerX, centerY, shiftX, shiftY) }
        renderIfIdle()
    }

    func setGlass(values: [KotlinFloat]) {
        let next = values.map { $0.floatValue }
        guard next != glass else { return }
        glass = next
        if let handle { applyGlass(handle) }
        renderIfIdle()
    }

    func setEffects(weather: Int32, screen: Int32, camera: Int32, cameraPaused: Bool, animates: Bool, framesPerSecond: Int32) {
        let next = (weather, screen, camera, cameraPaused)
        let fps = Float(framesPerSecond)
        guard next != effects || animates != self.animates || fps != self.framesPerSecond else { return }
        effects = next
        self.animates = animates
        self.framesPerSecond = fps
        if let handle { jt_effect_set_effects(handle, weather, screen, camera, cameraPaused) }
        displayLink?.preferredFrameRateRange = CAFrameRateRange(minimum: fps, maximum: fps, preferred: fps)
        displayLink?.isPaused = !animates
        renderIfIdle()
    }

    func setGlitch(top: Float, bottom: Float, left: Float, right: Float, shift: Float, strength: Float) {
        let next = [top, bottom, left, right, shift, strength]
        guard next != glitch else { return }
        glitch = next
        if let handle { jt_effect_set_glitch(handle, top, bottom, left, right, shift, strength) }
        renderIfIdle()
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
            renderIfIdle()
        } else {
            createRendererIfReady()
        }
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        if window != nil, !isAttached {
            isAttached = true
            EffectClock.attach()
        } else if window == nil, isAttached {
            isAttached = false
            EffectClock.detach()
        }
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
                UInt32(cover.width), UInt32(cover.height),
                isFront, effects.weather, effects.screen, effects.camera, effects.cameraPaused
            )
        }
        guard let created else {
            reportUnavailable()
            return
        }
        handle = created
        // 올린 뒤에는 표지 바이트를 들고 있지 않는다. 큰 표지는 한 장에 16MB 이고, 렌더러는 표지가 바뀔 때만 다시 만든다.
        self.cover = nil
        jt_effect_set_view(created, viewValues[0], viewValues[1], viewValues[2], viewValues[3], viewValues[4])
        jt_effect_set_glitch(created, glitch[0], glitch[1], glitch[2], glitch[3], glitch[4], glitch[5])
        applyGlass(created)
        renderIfIdle()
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
        // 움직일 것이 없으면 멈춰 두어 화면 갱신마다 깨지도 않는다.
        link.isPaused = !animates
        link.add(to: .main, forMode: .common)
        displayLink = link
    }

    private func stopLoop() {
        displayLink?.invalidate()
        displayLink = nil
    }

    private func renderIfIdle() {
        if !animates { renderFrame() }
    }

    @objc private func renderFrame() {
        guard let handle else { return }
        jt_effect_render(handle, Float(CACurrentMediaTime() - EffectClock.startTime))
    }
}

/// 렌더러가 받는 RGBA 바이트. 표지가 없거나 읽지 못하면 바탕색 한 점이다 — 표지가 없어도 이펙트는 그린다.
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
