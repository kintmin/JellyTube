import SwiftUI

private let coverSize = 1024

/// PocCover.kt 와 같은 그림이다: 세로 그라데이션 위에 흩뿌린 빛 방울.
private func makeCover() -> [UInt8] {
    var pixels = [UInt8](repeating: 0, count: coverSize * coverSize * 4)
    let space = CGColorSpaceCreateDeviceRGB()
    pixels.withUnsafeMutableBytes { buf in
        guard let ctx = CGContext(
            data: buf.baseAddress, width: coverSize, height: coverSize, bitsPerComponent: 8,
            bytesPerRow: coverSize * 4, space: space,
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        ) else { return }
        // CGContext 는 좌하단 원점이라 뒤집어 위쪽을 어두운 색으로 둔다.
        ctx.translateBy(x: 0, y: CGFloat(coverSize))
        ctx.scaleBy(x: 1, y: -1)
        func rgb(_ v: UInt32, _ a: CGFloat = 1) -> CGColor {
            CGColor(red: CGFloat((v >> 16) & 255) / 255, green: CGFloat((v >> 8) & 255) / 255,
                    blue: CGFloat(v & 255) / 255, alpha: a)
        }
        let grad = CGGradient(colorsSpace: space,
                              colors: [rgb(0x0B1D3A), rgb(0x3A6EA5), rgb(0xF2A65A)] as CFArray,
                              locations: [0, 0.6, 1])!
        ctx.drawLinearGradient(grad, start: .zero, end: CGPoint(x: 0, y: coverSize), options: [])
        var seed: UInt64 = 7
        func next() -> CGFloat {
            seed = seed &* 6364136223846793005 &+ 1442695040888963407
            return CGFloat(seed >> 40) / CGFloat(1 << 24)
        }
        let colors: [UInt32] = [0xFFD27F, 0xFF8A5B, 0x8FD3FF]
        for _ in 0..<40 {
            let x = next() * CGFloat(coverSize)
            let y = CGFloat(coverSize) * (0.45 + next() * 0.5)
            let r = 24 + next() * 70
            let c = colors[Int(next() * 3) % 3]
            let g = CGGradient(colorsSpace: space, colors: [rgb(c, 0.69), rgb(c, 0)] as CFArray,
                               locations: [0, 1])!
            ctx.drawRadialGradient(g, startCenter: CGPoint(x: x, y: y), startRadius: 0,
                                   endCenter: CGPoint(x: x, y: y), endRadius: r, options: [])
        }
    }
    return pixels
}

final class RainView: UIView {
    private var handle: UnsafeMutableRawPointer?
    private var link: CADisplayLink?
    private var start = CACurrentMediaTime()
    private var lastSize = CGSize.zero

    override func layoutSubviews() {
        super.layoutSubviews()
        let scale = window?.screen.scale ?? UIScreen.main.scale
        let px = CGSize(width: bounds.width * scale, height: bounds.height * scale)
        guard px.width > 0, px != lastSize else { return }
        lastSize = px
        #if NORUST
        backgroundColor = .black
        #else
        if let h = handle {
            wgpu_rain_resize(h, UInt32(px.width), UInt32(px.height))
        } else {
            let cover = makeCover()
            handle = cover.withUnsafeBufferPointer {
                wgpu_rain_create(Unmanaged.passUnretained(self).toOpaque(), UInt32(px.width), UInt32(px.height),
                                 $0.baseAddress, $0.count, UInt32(coverSize), UInt32(coverSize))
            }
            link = CADisplayLink(target: self, selector: #selector(tick))
            link?.add(to: .main, forMode: .common)
        }
        #endif
    }

    #if !NORUST
    @objc private func tick() {
        guard let h = handle else { return }
        wgpu_rain_render(h, Float(CACurrentMediaTime() - start))
    }
    #endif
}

struct RainRepresentable: UIViewRepresentable {
    func makeUIView(context: Context) -> RainView { RainView() }
    func updateUIView(_ uiView: RainView, context: Context) {}
}

@main
struct RainPocApp: App {
    var body: some Scene {
        WindowGroup { RainRepresentable().ignoresSafeArea() }
    }
}
