package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private val SWIM = SwimmingWave(period = 2.1f, waves = .92f, base = 1.4f, widening = 19f, power = 1.6f)
private val BODY = SpineBody(
    pointsOf(
        13f, -1.6f, 22f, -3.6f, 36f, -5.8f, 54f, -9.2f, 74f, -12.8f, 94f, -15.8f, 114f, -18f, 134f, -19.4f, 152f, -19.6f, 167f, -18.6f,
        180f, -16.6f, 189f, -13.6f, 195f, -9.8f, 198.4f, -5.8f, 200.4f, -2.2f, 202.4f, 1.6f, 199f, 6.8f, 190f, 11.4f, 179f, 15.2f,
        164f, 18f, 146f, 19.2f, 128f, 18.4f, 110f, 16.4f, 90f, 13.4f, 70f, 10f, 52f, 7f, 36f, 4.8f, 22f, 3.6f, 13f, 1.6f,
    ),
    yaw = -.46f,
    pitch = .17f,
    sway = SWIM,
)
private val FAN_FIN = pointsOf(
    -3f, 7f, 6f, 12f, 16f, 15.6f, 25f, 15f, 31f, 9.6f, 33f, 1f, 31f, -8f, 25f, -14f, 16f, -15f, 6f, -11.6f, -3f, -7f,
)
private val TAIL = pointsOf(
    30f, -4.6f, 20f, -8.4f, 10f, -11.4f, 1f, -10.8f, -4f, -5.6f, -5.4f, 0f, -4f, 5.6f, 1f, 10.8f, 10f, 11.4f, 20f, 8.4f, 30f, 4.6f,
)
private val SPINY_FIN = pointsOf(146f, -18f, 141f, -27f, 138f, -26.4f, 134f, -18f)
/** 위를 향해 넓게 갈라진 입. 앞끝에서 눈 아래까지 비스듬히 내려온다. */
private val MOUTH = pointsOf(200.8f, -.7f, 195f, 0f, 188.6f, 1.2f, 182f, 3f, 178f, 5.8f)
private val LOWER_LIP = pointsOf(200.8f, .3f, 195f, 1f, 188.8f, 2.3f, 182.6f, 4.2f, 179.2f, 6.4f)
private val GILL = pointsOf(167f, -8f, 162f, -1f, 161f, 7f, 165f, 14f)
private val MOTTLES = speckles(seed = 9, count = 60, x = 34f..186f, v = -.95f..0.2f, largest = 2.4f)

/** 단추처럼 늘어선 빛 점. x 와 v 를 번갈아 적는다. */
private val LIGHTS = Points().apply {
    fun row(v: Float, from: Float, to: Float, count: Int) =
        repeat(count) { add(Offset(lerp(from, to, it / (count - 1f)), v + .05f * sin(it * .5f + v * 4))) }
    row(v = .1f, from = 40f, to = 172f, count = 24)
    row(v = .42f, from = 34f, to = 176f, count = 27)
    row(v = .68f, from = 44f, to = 184f, count = 27)
    row(v = .88f, from = 58f, to = 182f, count = 22)
}

/** 미드십맨피시. 배에 늘어선 빛 점이 허밍에 맞춰 밝아졌다 어두워진다. */
internal val MidshipmanPicture = SeaCreaturePicture(Rect(-114f, -60f, 110f, 60f), stillAt = 1.05f) { t ->
    val body = BODY.pose(t)
    val row = sin(t * 2.6f) * .22f
    fill(body.fin(148f, 6f, -10f, 1.05f - row, .3f - row, FAN_FIN), Color(0xFF5C4654), alpha = .8f)
    longFins(body, t)
    trunk(body)
    hummingLights(body, t)
    head(body)
    val near = body.fin(150f, 7f, 15f, 1 + row, .5f + row, FAN_FIN)
    fill(near, gradient(Offset(near[0].x, 0f), Offset(near[5].x, 0f), Color(0xFF8D6C62), Color(0xFFD9B98C)), alpha = .94f)
    lines(Color(0xFFFFF0CD), width = .6f, alpha = .6f) {
        for (ray in -2..2) open(body.fin(150f, 7f, 15f, 1 + row, .5f + row, pointsOf(2f, ray * 3f, 15f, ray * 5f, 28f, ray * 5.6f)))
    }
}

private fun SeaPen.longFins(body: SpineBody.Pose, t: Float) {
    val web = Color(0xFFA88A76)
    val ray = Color(0xFFE9CFA4)
    fun height(f: Float) = sin(min(1f, f * 5) * PI.toFloat() / 2) * sin(min(1f, (1 - f) * 7) * PI.toFloat() / 2)
    val back = body.edgeFin(t, 126f, 26f, isBack = true, rays = 12, lean = .35f, ripple = 3.4f) { 9 * height(it) }
    val under = body.edgeFin(t, 116f, 26f, isBack = false, rays = 12, lean = .35f, ripple = 3.4f) { 7.6f * height(it) }
    for (fin in listOf(back, under)) {
        fill(fin.outline(), web, alpha = .72f)
        lines(ray, width = .45f, alpha = .5f) { fin.forEachRay { root, tip -> stroke(root, (root + tip) / 2f, tip) } }
    }
    fill(body.shape(SPINY_FIN), Color(0xFF8A6B62), alpha = .9f)
    val turn = SWIM.tailTurn(t, .5f)
    fill(body.tailFan(26f, turn, TAIL), web, alpha = .85f)
    lines(ray, width = .5f, alpha = .5f) {
        for (y in -3..3) open(body.tailFan(26f, turn, pointsOf(24f, y * 1.05f, 12f, y * 2.4f, -1f, y * 3f)))
    }
}

private fun SeaPen.trunk(body: SpineBody.Pose) {
    roundBody(body, Color(0xFF4D3A4C), Color(0xFF7A5C5C), Color(0xFFB08A64), Color(0xFFF0D592), widest = 140f)
    fill(body.back(24f, 196f) { f, x -> lerp(-.56f, -.4f, f) + .07f * sin(x * .16f) }, Color(0xFF33253A), alpha = .34f)
    speckle(body, MOTTLES, Color(0xFF2F2235), alpha = .26f)
    fill(body.belly(30f, 190f) { _, x -> .52f + .05f * sin(x * .1f) }, Color(0xFFFFE9B0), alpha = .26f)
    turnShade(body, light = Color(0xFFFFF0D6), shade = Color(0xFF180A1C))
}

private fun SeaPen.hummingLights(body: SpineBody.Pose, t: Float) {
    val hum = .5f + .5f * sin(t * 1.5f)
    for (index in 0 until LIGHTS.size) {
        val (x, v) = LIGHTS[index]
        val at = body.skin(x, v)
        val swell = (.5f + .5f * sin(x * .045f + t * 3 + v * 2)).let { it * it } * hum
        dot(at, .72f, Color(0xFFFFEEBF), alpha = .8f)
        dot(at, .4f + swell, HUM_LIGHT, alpha = .1f + .16f * hum, BlendMode.Plus)
        dot(at, 1 + 2.4f * swell, HUM_LIGHT, alpha = .03f + .06f * hum, BlendMode.Plus)
    }
}

private fun SeaPen.head(body: SpineBody.Pose) {
    val dark = Color(0xFF2A1C2C)
    line(body.shape(LOWER_LIP), Color(0xFFF3DDAA), width = 1.2f, alpha = .5f)
    line(body.shape(MOUTH), dark, width = .7f, alpha = .75f)
    line(body.shape(GILL), dark, width = 1f, alpha = .45f)
    fishEye(body.at(182f, -10.4f), radius = 4.4f, rim = Color(0xFF43303D), iris = Color(0xFF8F7053))
}

private val HUM_LIGHT = Color(0xFF3FC4FF)
