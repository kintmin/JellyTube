package com.kintmin.ios.adapter.swift

import com.kintmin.ios.bridge.IosRainEffectBridge
import com.kintmin.ios.bridge.IosRainEffectListener
import com.kintmin.presentation.platform.effect.IosRainEffectView
import com.kintmin.presentation.platform.effect.IosRainEffectViewFactory
import com.kintmin.presentation.platform.effect.RainEffectGlitch
import com.kintmin.presentation.platform.effect.RainEffectSettings
import platform.UIKit.UIView

internal class IosRainEffectViewAdapter(
    private val bridge: IosRainEffectBridge,
) : IosRainEffectViewFactory {

    override fun create(
        framesPerSecond: Int,
        resolutionScale: Float,
        maxCoverSide: Int,
        onCoverAspect: (Float) -> Unit,
        onUnavailable: () -> Unit,
    ): IosRainEffectView {
        val reportAspect = onCoverAspect
        val reportUnavailable = onUnavailable
        val listener = object : IosRainEffectListener {
            override fun onCoverAspect(aspect: Float) = reportAspect(aspect)
            override fun onUnavailable() = reportUnavailable()
        }
        val surface = bridge.create(listener, framesPerSecond, resolutionScale, maxCoverSide)
        return object : IosRainEffectView {
            override val view: UIView = surface.effectView()
            override fun setCover(imagePath: String?, fallbackArgb: Int) = surface.setCover(imagePath, fallbackArgb)
            override fun setView(zoom: Float, centerX: Float, centerY: Float, shiftX: Float, shiftY: Float) =
                surface.setCoverTransform(zoom, centerX, centerY, shiftX, shiftY)
            override fun setGlass(values: List<Float>) = surface.setGlass(values)
            override fun setEffects(settings: RainEffectSettings) =
                surface.setEffects(
                    settings.weather,
                    settings.screen,
                    settings.camera,
                    settings.isCameraPaused,
                    settings.animates(),
                    settings.framesPerSecond(),
                )
            override fun setGlitch(glitch: RainEffectGlitch) =
                surface.setGlitch(glitch.top, glitch.bottom, glitch.left, glitch.right, glitch.shift, glitch.strength)
            override fun release() = surface.tearDownEffect()
        }
    }
}
