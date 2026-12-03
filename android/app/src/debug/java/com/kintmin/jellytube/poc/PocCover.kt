package com.kintmin.jellytube.poc

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import java.io.ByteArrayOutputStream
import kotlin.random.Random

private const val SIZE = 1024

internal fun makePocCover(): Bitmap {
    val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(
        0f, 0f, 0f, SIZE.toFloat(),
        intArrayOf(0xFF0B1D3A.toInt(), 0xFF3A6EA5.toInt(), 0xFFF2A65A.toInt()),
        floatArrayOf(0f, 0.6f, 1f),
        Shader.TileMode.CLAMP,
    )
    c.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), paint)
    val rnd = Random(7)
    val colors = intArrayOf(0xFFFFD27F.toInt(), 0xFFFF8A5B.toInt(), 0xFF8FD3FF.toInt())
    repeat(40) {
        val x = rnd.nextFloat() * SIZE
        val y = SIZE * (0.45f + rnd.nextFloat() * 0.5f)
        val r = 24f + rnd.nextFloat() * 70f
        val color = colors[rnd.nextInt(colors.size)]
        paint.shader = RadialGradient(
            x, y, r,
            intArrayOf(color and 0x00FFFFFF or 0xB0000000.toInt(), color and 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP,
        )
        c.drawCircle(x, y, r, paint)
    }
    return bmp
}

internal fun Bitmap.toPngBytes(): ByteArray {
    val out = ByteArrayOutputStream()
    compress(Bitmap.CompressFormat.PNG, 100, out)
    return out.toByteArray()
}
