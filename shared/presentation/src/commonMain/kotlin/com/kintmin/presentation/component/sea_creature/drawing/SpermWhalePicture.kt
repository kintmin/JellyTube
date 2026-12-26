package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.util.lerp
import kotlin.math.sin
import kotlin.random.Random

private val SWIM = SwimmingWave(period = 4.9f, waves = .58f, base = .7f, widening = 11f, power = 2.3f)
private val BODY = SpineBody(
    pointsOf(
        17f, -1.2f, 25f, -4.2f, 35f, -7.8f, 46f, -11.2f, 55f, -13.4f, 59f, -15.4f, 63f, -14.6f, 68f, -16.6f, 72f, -16f, 78f, -18.8f,
        84f, -21.4f, 89f, -21f, 94f, -18.6f, 106f, -18.4f, 122f, -19f, 140f, -20.2f, 160f, -20.8f, 178f, -20.6f, 190f, -19.4f, 197f, -16f,
        200.6f, -9.6f, 201.2f, 0f, 199.4f, 6.6f, 195f, 10.4f, 184f, 11f, 170f, 11.6f, 160f, 13.6f, 150f, 17f, 136f, 19.8f, 120f, 20.8f,
        104f, 20f, 88f, 17.2f, 72f, 13.4f, 56f, 9.6f, 42f, 6.6f, 33f, 5f, 25f, 3.5f, 17f, 1f,
    ),
    yaw = -.3f,
    pitch = .15f,
    rise = SWIM,
)
private val FLIPPER = pointsOf(-2f, 5f, 5f, 7f, 12f, 7.4f, 18f, 5f, 21f, 0f, 20f, -4.6f, 14f, -6.4f, 6f, -5.6f, -2f, -4.4f)
private val FLUKE = mirrored(
    pointsOf(-4f, 1.8f, 1f, 3.6f, 5f, 9.4f, 9.5f, 17f, 14.5f, 24.6f, 20f, 30.4f, 20f, 30.4f, 18.4f, 21f, 16.6f, 11.6f, 17f, 5f, 13.4f, 0f),
)
private val FOREHEAD = pointsOf(
    199f, -7f, 197.6f, -14f, 190f, -17.4f, 176f, -18.4f, 160f, -18f, 160f, -13f, 176f, -12.6f, 190f, -10f, 197f, -3f,
)
private val NECK = pointsOf(150f, -19f, 143f, -10f, 140.4f, 0f, 142f, 9f, 147f, 15f)
private val LIP = pointsOf(195f, 9.8f, 184f, 10.2f, 170f, 10.8f, 160f, 12.4f, 153f, 14.4f)
private val LIP_SHADE = pointsOf(195f, 10.8f, 184f, 11.4f, 170f, 12f, 160f, 13.6f, 152f, 15.6f)
private val WRINKLES = Random(12).let { random ->
    List(40) { Offset(lerp(40f, 134f, random.nextFloat()), lerp(-.74f, .7f, random.nextFloat())) to lerp(7f, 20f, random.nextFloat()) }
}

/** 머리에 남은 이빨 자국. */
private val SCARS = listOf(
    pointsOf(163.5f, -6.4f, 168f, -8f, 172.5f, -9.2f),
    pointsOf(171f, 4.6f, 176f, 3f, 181f, 1.8f),
    pointsOf(180f, -2.4f, 186f, -4f, 192f, -5.2f),
    pointsOf(186f, 4.6f, 190f, 3f, 194f, 1.8f),
)

private const val CODA_CYCLE_SECONDS = 4.6f
private const val CLICK_SECONDS = 1.1f

/** 딸깍 소리 다섯 번의 때. 사이를 두 번 길게, 두 번 짧게 둔다. */
private val CODA = floatArrayOf(.4f, .92f, 1.44f, 1.66f, 1.88f)

/** 향유고래. 네모난 머리 앞으로 딸깍 소리가 번져 나간다. */
internal val SpermWhalePicture = SeaCreaturePicture(Rect(-116f, -58f, 134f, 64f), stillAt = 3.6f) { t ->
    moved(radians = -.05f) {
        val body = BODY.pose(t)
        spermWhale(body, t)
        val forehead = body.at(201f, -3f)
        for (click in CODA) {
            val since = t % CODA_CYCLE_SECONDS - click
            val f = since / CLICK_SECONDS
            if (f <= 0 || f >= 1) continue
            wave(forehead - Offset(14f, 0f), 17 + since * 34, -.62f, .62f, Color(0xFFD3F0FF), 1.7f * (1 - f * .6f), alpha = .7f * (1 - f))
        }
    }
}

private fun SeaPen.spermWhale(body: SpineBody.Pose, t: Float) {
    val flap = sin(SWIM.beat * t * .5f) * .16f
    fill(body.fin(138f, 13f, -8f, .9f + flap * .5f, .46f + flap, FLIPPER), Color(0xFF2B3440))
    tailFluke(body, SWIM.tailTurn(t, .62f), FLUKE, Color(0xFF2C3642), Color(0xFF4C5A68), ridge = Color(0xFF93A6B4))
    val jaw = body.shape(lowerJaw(gape = 1.8f + .6f * sin(t * .8f)))
    fill(jaw, gradient(body.at(170f, 11f), body.at(170f, 19f), Color(0xFFE9EEF0), Color(0xFF8B9AA6)))
    roundBody(body, Color(0xFF46566A), Color(0xFF5E6D7E), Color(0xFF75838F), Color(0xFF8F9AA3))
    fill(body.belly(28f, 170f) { f, x -> lerp(.5f, .3f, f) + .05f * sin(x * .12f) }, Color(0xFFA9B4BA), alpha = .22f)
    fill(body.back(24f, 197f) { f, x -> lerp(-.5f, -.42f, f) + .05f * sin(x * .09f) }, Color(0xFF25313F), alpha = .36f)
    line(body.shape(NECK), Color(0xFF17212C), width = 5f, alpha = .1f)
    line(body.shape(NECK), Color(0xFF17212C), width = 2f, alpha = .16f)
    fill(body.shape(FOREHEAD), Color(0xFFB7C6D1), alpha = .2f)
    lines(Color(0xFF1E2935), width = .9f, alpha = .3f) { for ((at, length) in WRINKLES) open(wrinkle(body, at, length)) }
    lines(Color(0xFFC2CED6), width = .5f, alpha = .2f) {
        for ((at, length) in WRINKLES) open(wrinkle(body, at + Offset(0f, .045f), length))
    }
    lines(Color(0xFFE4EDF2), width = .7f, alpha = .3f) { SCARS.forEach { open(body.shape(it)) } }
    rimLight(body, 30f, 192f, Color(0xFFD6E9F3))
    shimmer(body, t, from = 44f, span = 140f, Color(0xFF8FC3DC), alpha = .15f)
    line(body.shape(LIP), Color(0xFFF2F5F5), width = 1.3f, alpha = .7f)
    line(body.shape(LIP_SHADE), Color(0xFF18222D), width = .8f, alpha = .7f)
    whaleEye(body.at(149.6f, 9.4f), radius = 1.2f, socket = Color(0xFF27323E))
    val near = body.fin(139f, 14.6f, 12f, .86f + flap * .5f, .5f + flap, FLIPPER)
    fill(near, gradient(near[1], near[4], Color(0xFF64748A), Color(0xFF35414F)))
    line(near.first(5), Color(0xFFC9DBE5), width = .7f, alpha = .35f)
}

/** 가늘고 긴 아래턱. [gape] 만큼 벌린다. */
private fun lowerJaw(gape: Float) = pointsOf(
    138f, 8f, 160f, 11 + gape * .2f, 178f, 11.2f + gape * .8f, 189f, 11.4f + gape * 1.2f, 193.4f, 12.6f + gape * 1.3f,
    190f, 14.4f + gape * 1.2f, 177f, 15 + gape * .8f, 163f, 15.8f + gape * .3f, 152f, 17.2f, 140f, 17.6f,
)

private fun wrinkle(body: SpineBody.Pose, at: Offset, length: Float) = points(5) {
    body.skin(at.x + length * (it / 4f - .5f), at.y + .018f * sin(it * 1.4f + length))
}
