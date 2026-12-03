package com.kintmin.jellytube.poc

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.view.Choreographer
import android.view.View
import androidx.annotation.RequiresApi

@RequiresApi(33)
internal class AgslRainView(context: Context, cover: Bitmap, fps: Int) : View(context) {
    private val shader = RuntimeShader(RAIN_SHADER)
    private val paint = Paint()
    private val startNanos = System.nanoTime()
    private val frameIntervalNanos = 1_000_000_000L / fps
    private var lastNanos = 0L
    private var running = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (frameTimeNanos - lastNanos >= frameIntervalNanos - 2_000_000L) {
                lastNanos = frameTimeNanos
                invalidate()
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        shader.setInputShader("cover", BitmapShader(cover, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))
        shader.setFloatUniform("coverSize", cover.width.toFloat(), cover.height.toFloat())
        paint.shader = shader
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        running = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    override fun onDetachedFromWindow() {
        running = false
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        shader.setFloatUniform("iResolution", width.toFloat(), height.toFloat())
        shader.setFloatUniform("iTime", (System.nanoTime() - startNanos) / 1e9f)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }
}
