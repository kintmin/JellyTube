package com.kintmin.ios.bridge

import platform.UIKit.UIView

/**
 * Swift 가 구현하는 감상모드 이펙트 렌더러. Rust 의 C 함수(`jt_effect_*`)는 Swift 가 부른다 — Kotlin 이
 * cinterop 으로 부르면 Windows 에서 iOS 컴파일이 통째로 꺼진다.
 */
interface IosRainEffectBridge {
    /** 그리는 속도·해상도 배율·표지 크기 상한은 Kotlin 이 정해 넘긴다. [isFront] 층은 글씨 앞에 투명하게 겹친다. */
    fun create(
        listener: IosRainEffectListener,
        framesPerSecond: Int,
        resolutionScale: Float,
        maxCoverSide: Int,
        isFront: Boolean,
    ): IosRainEffectSurface
}

/** Swift 가 Kotlin 에 알리는 창구. 함수 타입 대신 인터페이스로 두어 Swift 시그니처가 원시 타입으로 남게 한다. */
interface IosRainEffectListener {
    /** 표지를 읽을 때마다 비율(너비 ÷ 높이)을 알린다. */
    fun onCoverAspect(aspect: Float)

    /** 렌더러를 만들 수 없을 때 한 번 부른다. */
    fun onUnavailable()
}

interface IosRainEffectSurface {
    fun effectView(): UIView

    /** 경로가 없거나 읽지 못하면 [fallbackArgb] 한 점을 깐다. 색은 Kotlin 테마가 정한다. */
    fun setCover(imagePath: String?, fallbackArgb: Int)
    fun setCoverTransform(zoom: Float, centerX: Float, centerY: Float, shiftX: Float, shiftY: Float)

    /** 판 하나가 x, y, w, h, radius 다섯 값이다. */
    fun setGlass(values: List<Float>)

    /**
     * 값은 Kotlin enum 의 ordinal 이다. [animates] 가 거짓이면 매 프레임 그리지 않고 값이 바뀔 때만 그리고,
     * 참이면 초당 [framesPerSecond] 장 그린다.
     */
    fun setEffects(weather: Int, screen: Int, camera: Int, cameraPaused: Boolean, animates: Boolean, framesPerSecond: Int)

    /** 위아래는 화면 높이 대비, 좌우와 밀림은 화면 너비 대비다. [strength] 가 0 이면 덩어리가 없다. */
    fun setGlitch(top: Float, bottom: Float, left: Float, right: Float, shift: Float, strength: Float)

    /** 렌더러와 화면 갱신을 내린다. 다시 쓰지 않는다. */
    fun tearDownEffect()
}
