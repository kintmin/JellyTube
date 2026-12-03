package com.kintmin.jellytube.poc

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.view.Choreographer
import android.view.Surface as AndroidSurface
import org.jetbrains.skia.BackendRenderTarget
import org.jetbrains.skia.ColorSpace
import org.jetbrains.skia.DirectContext
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.FramebufferFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Shader
import org.jetbrains.skia.Surface
import org.jetbrains.skia.SurfaceColorFormat
import org.jetbrains.skia.SurfaceOrigin
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

// SkikoSurfaceView 를 쓰지 않는다: 알파 없는 EGL 설정에 장면을 UI 스레드에서 Picture 로 녹화해 넘기는 구조라 전력을 재는 데 맞지 않는다.
internal class SkikoRainSurfaceView(
    context: Context,
    private val coverPng: ByteArray,
    private val coverWidth: Int,
    private val coverHeight: Int,
    private val fps: Int,
    private val scale: Float,
    private val frameRateHint: Boolean,
) : GLSurfaceView(context) {

    private val frameIntervalNanos = 1_000_000_000L / fps
    private var lastNanos = 0L
    private var running = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (frameTimeNanos - lastNanos >= frameIntervalNanos - 2_000_000L) {
                lastNanos = frameTimeNanos
                requestRender()
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 0, 8)
        setRenderer(RainRenderer())
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (scale < 1f && w > 0 && h > 0) {
            holder.setFixedSize((w * scale).toInt(), (h * scale).toInt())
        }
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

    override fun surfaceChanged(holder: android.view.SurfaceHolder, format: Int, w: Int, h: Int) {
        super.surfaceChanged(holder, format, w, h)
        if (frameRateHint) {
            holder.surface.setFrameRate(fps.toFloat(), AndroidSurface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE)
        }
    }

    private inner class RainRenderer : Renderer {
        private var ctx: DirectContext? = null
        private var target: BackendRenderTarget? = null
        private var surface: Surface? = null
        private var image: Image? = null
        private var builder: RuntimeShaderBuilder? = null
        private var paint: Paint? = null
        private var width = 0
        private var height = 0
        private val startNanos = System.nanoTime()

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            ctx = DirectContext.makeGL()
            val img = Image.makeFromEncoded(coverPng)
            image = img
            val b = RuntimeShaderBuilder(RuntimeEffect.makeForShader(RAIN_SHADER))
            b.child("cover", img.makeShader(FilterTileMode.CLAMP, FilterTileMode.CLAMP, SamplingMode.LINEAR))
            b.uniform("coverSize", coverWidth.toFloat(), coverHeight.toFloat())
            builder = b
            paint = Paint()
        }

        override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
            width = w
            height = h
            surface?.close()
            target?.close()
            val fb = IntArray(1)
            GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, fb, 0)
            val t = BackendRenderTarget.makeGL(w, h, 0, 8, fb[0], FramebufferFormat.GR_GL_RGBA8)
            target = t
            surface = Surface.makeFromBackendRenderTarget(
                ctx!!, t, SurfaceOrigin.BOTTOM_LEFT, SurfaceColorFormat.RGBA_8888, ColorSpace.sRGB,
            )
        }

        override fun onDrawFrame(gl: GL10?) {
            val s = surface ?: return
            val b = builder ?: return
            val p = paint ?: return
            b.uniform("iResolution", width.toFloat(), height.toFloat())
            b.uniform("iTime", (System.nanoTime() - startNanos) / 1e9f)
            val shader: Shader = b.makeShader()
            p.shader = shader
            s.canvas.drawPaint(p)
            shader.close()
            ctx!!.flush()
        }
    }
}
