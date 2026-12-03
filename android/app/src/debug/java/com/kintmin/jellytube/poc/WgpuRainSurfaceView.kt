package com.kintmin.jellytube.poc

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.HandlerThread
import android.view.Choreographer
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.Surface as AndroidSurface
import java.nio.ByteBuffer

// 그리기는 전용 스레드에서 한다. Fifo 표시 모드라 get_current_texture 가 vsync 까지 막힐 수 있어 메인 스레드에 두지 않는다.
internal class WgpuRainSurfaceView(
    context: Context,
    private val cover: Bitmap,
    private val fps: Int,
    private val scale: Float,
    private val frameRateHint: Boolean,
    private val timerPacing: Boolean,
) : SurfaceView(context), SurfaceHolder.Callback {

    private val coverBuffer: ByteBuffer = ByteBuffer.allocateDirect(cover.width * cover.height * 4).also {
        cover.copyPixelsToBuffer(it)
        it.rewind()
    }
    private var handle = 0L
    private var thread: HandlerThread? = null
    @Volatile private var running = false

    init {
        holder.addCallback(this)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (scale < 1f && w > 0 && h > 0) {
            holder.setFixedSize((w * scale).toInt(), (h * scale).toInt())
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) = Unit

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (handle == 0L) {
            handle = WgpuRainNative.create(holder.surface, width, height, coverBuffer, cover.width, cover.height)
            startLoop()
        } else {
            WgpuRainNative.resize(handle, width, height)
        }
        if (frameRateHint) {
            holder.surface.setFrameRate(fps.toFloat(), AndroidSurface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE)
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        stopLoop()
        if (handle != 0L) {
            WgpuRainNative.destroy(handle)
            handle = 0L
        }
    }

    private fun startLoop() {
        val t = HandlerThread("wgpu-rain").also { it.start() }
        thread = t
        running = true
        val handler = Handler(t.looper)
        val startNanos = System.nanoTime()
        val interval = 1_000_000_000L / fps
        if (timerPacing) {
            handler.post(object : Runnable {
                var next = System.nanoTime()
                override fun run() {
                    if (!running) return
                    WgpuRainNative.render(handle, (System.nanoTime() - startNanos) / 1e9f)
                    next += interval
                    val waitMs = (next - System.nanoTime()) / 1_000_000L
                    if (waitMs > 0) {
                        handler.postDelayed(this, waitMs)
                    } else {
                        next = System.nanoTime()
                        handler.post(this)
                    }
                }
            })
        } else {
            handler.post {
                val choreographer = Choreographer.getInstance()
                var last = 0L
                choreographer.postFrameCallback(object : Choreographer.FrameCallback {
                    override fun doFrame(frameTimeNanos: Long) {
                        if (!running) return
                        if (frameTimeNanos - last >= interval - 2_000_000L) {
                            last = frameTimeNanos
                            WgpuRainNative.render(handle, (System.nanoTime() - startNanos) / 1e9f)
                        }
                        choreographer.postFrameCallback(this)
                    }
                })
            }
        }
    }

    private fun stopLoop() {
        running = false
        thread?.quitSafely()
        thread?.join()
        thread = null
    }
}
