package com.kintmin.presentation.platform

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import java.nio.ByteBuffer

/** 전력을 가른 것은 렌더러가 아니라 프레임 수와 픽셀 수였다. */
private const val FRAMES_PER_SECOND = 30
private const val RESOLUTION_SCALE = 0.5f

internal class RainCover(val pixels: ByteBuffer, val width: Int, val height: Int)

/**
 * 비 이펙트를 그리는 표면. 네이티브 호출은 전부 전용 렌더 스레드에서 한다 — 표시 모드가 Fifo 라
 * 그리기가 vsync 까지 막힐 수 있어 메인 스레드에 두지 않는다.
 */
internal class RainEffectView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {

    var onUnavailable: () -> Unit = {}

    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    // 표면보다 먼저 올 수 있어 메인 스레드가 마지막 값을 두고, 렌더 스레드는 그것을 읽어 건다.
    @Volatile private var cover: RainCover? = null
    @Volatile private var view = floatArrayOf(1f, 0.5f, 0.5f, 0f, 0f)
    @Volatile private var glass = FloatArray(0)
    @Volatile private var isRunning = false

    // 아래는 렌더 스레드에서만 읽고 쓴다.
    private var handle = 0L
    private var surfaceSize: Pair<Int, Int>? = null
    private var reportedUnavailable = false
    private val startNanos = System.nanoTime()

    init {
        holder.addCallback(this)
    }

    fun setCover(cover: RainCover) {
        this.cover = cover
        onRenderThread {
            // 표지가 바뀌면 텍스처를 다시 만든다. 표지는 플레이리스트가 바뀔 때만 바뀐다.
            destroyRenderer()
            createRendererIfReady()
        }
    }

    fun setView(zoom: Float, centerX: Float, centerY: Float, shiftX: Float, shiftY: Float) {
        val values = floatArrayOf(zoom, centerX, centerY, shiftX, shiftY)
        view = values
        onRenderThread {
            if (handle != 0L) RainEffectNative.setView(handle, values[0], values[1], values[2], values[3], values[4])
        }
    }

    fun setGlass(values: FloatArray) {
        glass = values
        onRenderThread { if (handle != 0L) RainEffectNative.setGlass(handle, values) }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) holder.setFixedSize((w * RESOLUTION_SCALE).toInt(), (h * RESOLUTION_SCALE).toInt())
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (thread != null) return
        val started = HandlerThread("rain-effect").also { it.start() }
        thread = started
        handler = Handler(started.looper)
        isRunning = true
        onRenderThread { startFrameLoop() }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        val surface = holder.surface
        onRenderThread {
            surfaceSize = width to height
            if (handle == 0L) createRendererIfReady() else RainEffectNative.resize(handle, width, height)
        }
        // 알리지 않으면 이펙트를 그리는 동안 디스플레이가 최고 주사율로 올라간다.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            surface.setFrameRate(FRAMES_PER_SECOND.toFloat(), Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE)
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
        val cover = cover ?: return
        if (!RainEffectNative.isLoaded) return reportUnavailable()
        cover.pixels.rewind()
        handle = RainEffectNative.create(holder.surface, size.first, size.second, cover.pixels, cover.width, cover.height)
        if (handle == 0L) return reportUnavailable()
        val view = view
        RainEffectNative.setView(handle, view[0], view[1], view[2], view[3], view[4])
        RainEffectNative.setGlass(handle, glass)
    }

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

    private fun startFrameLoop() {
        val choreographer = Choreographer.getInstance()
        val interval = 1_000_000_000L / FRAMES_PER_SECOND
        var last = 0L
        choreographer.postFrameCallback(object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!isRunning) return
                // 디스플레이 주기에 맞춰 오는 콜백 중 간격을 채운 것만 그린다. 2ms 는 콜백 시각의 흔들림 몫이다.
                if (frameTimeNanos - last >= interval - 2_000_000L && handle != 0L) {
                    last = frameTimeNanos
                    RainEffectNative.render(handle, (System.nanoTime() - startNanos) / 1e9f)
                }
                choreographer.postFrameCallback(this)
            }
        })
    }

    private fun onRenderThread(block: () -> Unit) {
        handler?.post(block)
    }
}
