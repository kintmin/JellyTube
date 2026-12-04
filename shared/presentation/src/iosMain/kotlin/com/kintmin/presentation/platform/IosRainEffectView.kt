package com.kintmin.presentation.platform

import platform.UIKit.UIView

/**
 * iOS 의 이펙트 렌더러 뷰. 구현은 iOS 조립 모듈이 Swift 쪽 엔진에 잇는다 — Rust 의 C 함수를 이 모듈이
 * cinterop 으로 직접 부르면 Windows 에서 이 모듈의 iOS 컴파일이 통째로 꺼진다.
 */
interface IosRainEffectView {
    val view: UIView

    /** 표지를 읽어 텍스처로 올린다. 경로가 없거나 읽지 못하면 [fallbackArgb] 한 점을 깐다. */
    fun setCover(imagePath: String?, fallbackArgb: Int)
    fun setView(zoom: Float, centerX: Float, centerY: Float, shiftX: Float, shiftY: Float)

    /** 판 하나가 x, y, w, h, radius 다섯 값이다. */
    fun setGlass(values: List<Float>)
    fun setEffects(settings: RainEffectSettings)
    fun setGlitch(glitch: RainEffectGlitch)
    fun release()
}

fun interface IosRainEffectViewFactory {
    /**
     * @param isFront 글씨 앞에 투명하게 겹치는 층이다.
     * @param onCoverAspect 표지를 읽을 때마다 비율(너비 ÷ 높이)을 알린다.
     * @param onUnavailable 렌더러를 만들 수 없을 때 한 번 부른다.
     */
    fun create(
        framesPerSecond: Int,
        resolutionScale: Float,
        maxCoverSide: Int,
        isFront: Boolean,
        onCoverAspect: (Float) -> Unit,
        onUnavailable: () -> Unit,
    ): IosRainEffectView
}
