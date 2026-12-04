package com.kintmin.presentation.platform

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import java.nio.ByteBuffer

internal class RainCover(val pixels: ByteBuffer, val width: Int, val height: Int)

/**
 * 두 층이 같은 시각으로 그려야 흔들림이 맞는다. 기준은 첫 층이 창에 붙을 때 잡고 모든 층이 떨어지면 버린다 —
 * 프로세스 전체에 하나로 두면 렌더러에 넘기는 f32 시각이 앱 수명만큼 커져 정밀도를 잃는다. 메인 스레드에서만 바꾼다.
 */
private object EffectClock {
    private var attached = 0
    @Volatile var startNanos = System.nanoTime()
        private set

    fun attach() {
        if (attached++ == 0) startNanos = System.nanoTime()
    }

    fun detach() {
        attached--
    }
}

/**
 * 이펙트를 그리는 표면. 네이티브 호출은 전부 전용 렌더 스레드에서 한다 — 표시 모드가 Fifo 라
 * 그리기가 vsync 까지 막힐 수 있어 메인 스레드에 두지 않는다.
 *
 * 움직일 것이 없으면 매 프레임 그리지 않고 값이 바뀔 때만 한 장 그린다.
 */
internal class RainEffectView(context: Context, private val isFront: Boolean) : SurfaceView(context), SurfaceHolder.Callback {

    var onUnavailable: () -> Unit = {}

    /** 표지를 읽을 때마다 비율(너비 ÷ 높이)을 메인 스레드로 알린다. */
    var onCoverAspect: (Float) -> Unit = {}

    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    // 표면보다 먼저 올 수 있어 메인 스레드가 마지막 값을 두고, 렌더 스레드는 그것을 읽어 건다.
    // 표지는 경로만 들고 렌더러를 만들 때 읽는다. 읽은 바이트는 올린 뒤 들고 있지 않는다 — 큰 표지는 한 장에
    // 16MB 이고, 표면을 다시 만드는 일(백그라운드에서 돌아올 때)은 드물다.
    @Volatile private var coverPath: String? = null
    @Volatile private var hasCoverPath = false
    @Volatile private var view = floatArrayOf(1f, 0.5f, 0.5f, 0f, 0f)
    @Volatile private var glass = FloatArray(0)
    @Volatile private var effects = RainEffectSettings.NONE
    @Volatile private var glitch = RainEffectGlitch.NONE
    @Volatile private var isRunning = false

    // 아래는 렌더 스레드에서만 읽고 쓴다.
    private var handle = 0L
    private var surfaceSize: Pair<Int, Int>? = null
    private var reportedUnavailable = false
    private var isAnimating = false
    private var isLooping = false
    private var lastFrameNanos = 0L
    private var framesPerSecond = RAIN_EFFECT_FRAMES_PER_SECOND

    init {
        holder.addCallback(this)
        if (isFront) {
            // 트리에서는 Compose 아래에 두어 누르기는 Compose 가 받고, 합성만 창 맨 위로 올린다.
            setZOrderOnTop(true)
            holder.setFormat(PixelFormat.TRANSLUCENT)
        }
    }

    fun setCoverPath(path: String?) {
        if (hasCoverPath && path == coverPath) return
        coverPath = path
        hasCoverPath = true
        onRenderThread {
            // 표지가 바뀌면 텍스처를 다시 만든다. 표지는 플레이리스트가 바뀔 때만 바뀐다.
            destroyRenderer()
            createRendererIfReady()
            renderIfIdle()
        }
    }

    fun setView(zoom: Float, centerX: Float, centerY: Float, shiftX: Float, shiftY: Float) {
        val values = floatArrayOf(zoom, centerX, centerY, shiftX, shiftY)
        if (values.contentEquals(view)) return
        view = values
        onRenderThread {
            if (handle != 0L) RainEffectNative.setView(handle, values[0], values[1], values[2], values[3], values[4])
            renderIfIdle()
        }
    }

    fun setGlass(values: FloatArray) {
        if (values.contentEquals(glass)) return
        glass = values
        onRenderThread {
            if (handle != 0L) RainEffectNative.setGlass(handle, values)
            renderIfIdle()
        }
    }

    fun setEffects(settings: RainEffectSettings) {
        if (settings == effects) return
        effects = settings
        onRenderThread {
            if (handle != 0L) applyEffects(settings)
            updateAnimating()
            renderIfIdle()
        }
    }

    fun setGlitch(glitch: RainEffectGlitch?) {
        val g = glitch ?: RainEffectGlitch.NONE
        if (g == this.glitch) return
        this.glitch = g
        onRenderThread {
            if (handle == 0L) return@onRenderThread
            RainEffectNative.setGlitch(handle, g.top, g.bottom, g.left, g.right, g.shift, g.strength)
            renderIfIdle()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        EffectClock.attach()
    }

    override fun onDetachedFromWindow() {
        EffectClock.detach()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) holder.setFixedSize((w * RAIN_EFFECT_RESOLUTION_SCALE).toInt(), (h * RAIN_EFFECT_RESOLUTION_SCALE).toInt())
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (thread != null) return
        val started = HandlerThread("rain-effect").also { it.start() }
        thread = started
        handler = Handler(started.looper)
        isRunning = true
        // 앞 스레드가 끝나며 남긴 반복 표시를 지운다. 그 스레드의 콜백은 다시 오지 않는다.
        onRenderThread { isLooping = false }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        onRenderThread {
            surfaceSize = width to height
            if (handle == 0L) createRendererIfReady() else RainEffectNative.resize(handle, width, height)
            updateAnimating(force = true)
            renderIfIdle()
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        val stopping = thread ?: return
        isRunning = false
        // 표면이 사라지기 전에 렌더러를 내려야 하므로 렌더 스레드가 끝낼 때까지 기다린다.
        onRenderThread {
            destroyRenderer()
            surfaceSize = null
        }
        stopping.quitSafely()
        stopping.join()
        thread = null
        handler = null
    }

    private fun createRendererIfReady() {
        val size = surfaceSize ?: return
        if (!hasCoverPath) return
        if (!RainEffectNative.isLoaded) return reportUnavailable()
        val cover = decodeCover(coverPath)
        mainHandler.post { onCoverAspect(cover.width / cover.height.toFloat()) }
        val e = effects
        handle = RainEffectNative.create(
            holder.surface, size.first, size.second, cover.pixels, cover.width, cover.height,
            isFront, e.weather, e.screen, e.camera, e.isCameraPaused,
        )
        if (handle == 0L) return reportUnavailable()
        val view = view
        RainEffectNative.setView(handle, view[0], view[1], view[2], view[3], view[4])
        RainEffectNative.setGlass(handle, glass)
        val g = glitch
        RainEffectNative.setGlitch(handle, g.top, g.bottom, g.left, g.right, g.shift, g.strength)
    }

    private fun applyEffects(e: RainEffectSettings) =
        RainEffectNative.setEffects(handle, e.weather, e.screen, e.camera, e.isCameraPaused)

    private fun destroyRenderer() {
        if (handle == 0L) return
        RainEffectNative.destroy(handle)
        handle = 0L
    }

    private fun reportUnavailable() {
        if (reportedUnavailable) return
        reportedUnavailable = true
        mainHandler.post { onUnavailable() }
    }

    /** 움직일 것이 있을 때만 프레임 수를 알린다. 알리지 않으면 그리는 동안 디스플레이가 최고 주사율로 올라간다. */
    private fun updateAnimating(force: Boolean = false) {
        val animating = effects.animates(isFront)
        val fps = effects.framesPerSecond(isFront)
        if (animating == isAnimating && fps == framesPerSecond && !force) return
        isAnimating = animating
        framesPerSecond = fps
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val surface = holder.surface
            if (surface.isValid) {
                val rate = if (animating) fps.toFloat() else 0f
                surface.setFrameRate(rate, Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE)
            }
        }
        startFrameLoopIfNeeded()
    }

    private fun renderIfIdle() {
        if (!isAnimating && handle != 0L) renderNow()
    }

    private fun renderNow() = RainEffectNative.render(handle, (System.nanoTime() - EffectClock.startNanos) / 1e9f)

    private fun startFrameLoopIfNeeded() {
        if (!isAnimating || isLooping || !isRunning) return
        isLooping = true
        lastFrameNanos = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    // 움직일 것이 없으면 다음 콜백을 걸지 않아 vsync 마다 깨지도 않는다.
    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isRunning || !isAnimating) {
                isLooping = false
                return
            }
            // 디스플레이 주기에 맞춰 오는 콜백 중 간격을 채운 것만 그린다. 2ms 는 콜백 시각의 흔들림 몫이다.
            val interval = 1_000_000_000L / framesPerSecond
            if (frameTimeNanos - lastFrameNanos >= interval - 2_000_000L && handle != 0L) {
                lastFrameNanos = frameTimeNanos
                renderNow()
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private fun onRenderThread(block: () -> Unit) {
        handler?.post(block)
    }
}
