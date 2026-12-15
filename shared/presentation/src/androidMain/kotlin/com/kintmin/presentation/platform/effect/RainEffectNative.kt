package com.kintmin.presentation.platform.effect

import android.view.Surface
import androidx.annotation.Keep
import java.nio.ByteBuffer

/**
 * Rust 렌더러의 JNI 입구. 렌더 스레드 한 곳에서만 부른다.
 * JNI 심볼이 이 클래스의 패키지·이름으로 묶여 R8 이 이름을 바꾸지 못하게 둔다.
 */
@Keep
internal object RainEffectNative {

    /** 라이브러리를 싣지 못한 기기(ABI 가 없거나 깨진 설치)에서는 거짓이다. */
    val isLoaded: Boolean = runCatching { System.loadLibrary("jellytube_effect") }.isSuccess

    /**
     * 만들지 못하면 0 이다. [cover] 는 direct 버퍼의 RGBA 바이트다. 이펙트 값은 enum 의 ordinal 이다.
     */
    @JvmStatic external fun create(
        surface: Surface,
        width: Int,
        height: Int,
        cover: ByteBuffer,
        coverWidth: Int,
        coverHeight: Int,
        weather: Int,
        screen: Int,
        camera: Int,
        cameraPaused: Boolean,
    ): Long
    @JvmStatic external fun resize(handle: Long, width: Int, height: Int)
    @JvmStatic external fun setView(handle: Long, zoom: Float, centerX: Float, centerY: Float, shiftX: Float, shiftY: Float)

    /** 판 하나가 x, y, w, h, radius 다섯 값이다. */
    @JvmStatic external fun setGlass(handle: Long, values: FloatArray)
    /** 고른 이펙트를 만들지 못하면 false 다. 렌더러를 만들지 못했을 때처럼 표지만 띄운다. */
    @JvmStatic external fun setEffects(handle: Long, weather: Int, screen: Int, camera: Int, cameraPaused: Boolean): Boolean
    @JvmStatic external fun setGlitch(handle: Long, top: Float, bottom: Float, left: Float, right: Float, shift: Float, strength: Float)
    @JvmStatic external fun render(handle: Long, time: Float)
    @JvmStatic external fun destroy(handle: Long)
}
