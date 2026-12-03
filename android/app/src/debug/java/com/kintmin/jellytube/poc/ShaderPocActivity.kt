package com.kintmin.jellytube.poc

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.ImageView

// adb shell am start -n <앱>/com.kintmin.jellytube.poc.ShaderPocActivity --es mode skiko|agsl|static --ei fps 30 --ef scale 0.5 --ez hint true
class ShaderPocActivity : Activity() {
    private val sampler by lazy { PowerSampler(this) }

    override fun onResume() {
        super.onResume()
        sampler.start()
    }

    override fun onPause() {
        sampler.stop()
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val mode = intent.getStringExtra("mode") ?: "skiko"
        val fps = intent.getIntExtra("fps", 30)
        val scale = intent.getFloatExtra("scale", 1f)
        val hint = intent.getBooleanExtra("hint", false)
        Log.i(TAG, "start mode=$mode fps=$fps scale=$scale hint=$hint sdk=${Build.VERSION.SDK_INT}")

        val cover = makePocCover()
        val view: View = when (mode) {
            "static" -> ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setImageBitmap(cover)
            }
            "agsl" -> AgslRainView(this, cover, fps)
            else -> SkikoRainSurfaceView(this, cover.toPngBytes(), cover.width, cover.height, fps, scale, hint)
        }
        setContentView(view)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    }

    private companion object {
        const val TAG = "ShaderPoc"
    }
}
