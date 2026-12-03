package com.kintmin.jellytube.poc

import android.view.Surface
import java.nio.ByteBuffer

internal object WgpuRainNative {
    init {
        System.loadLibrary("wgpu_rain")
    }

    @JvmStatic external fun create(surface: Surface, width: Int, height: Int, cover: ByteBuffer, coverW: Int, coverH: Int): Long

    @JvmStatic external fun resize(handle: Long, width: Int, height: Int)

    @JvmStatic external fun render(handle: Long, timeSec: Float)

    @JvmStatic external fun destroy(handle: Long)
}
