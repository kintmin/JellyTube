package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SWIM = SwimmingWave(period = 2.9f, waves = .62f, base = .8f, widening = 13f, power = 2.1f)
private val BODY = SpineBody(
    pointsOf(
        17f, -1.2f, 25f, -4f, 35f, -7.2f, 48f, -11f, 64f, -15.4f, 82f, -19.4f, 100f, -22.4f, 118f, -24f, 136f, -23.6f, 152f, -21.6f,
        166f, -18.4f, 178f, -14.6f, 188f, -10f, 195f, -5.4f, 199.6f, -.8f, 200.6f, 3f, 197.6f, 7.6f, 190f, 11.8f, 180f, 15.4f, 167f, 19f,
        151f, 22f, 134f, 23.6f, 116f, 23.2f, 98f, 20.8f, 80f, 16.6f, 62f, 11.8f, 46f, 7.8f, 35f, 5.4f, 25f, 3.4f, 17f, 1f,
    ),
    yaw = -.32f,
    pitch = .14f,
    rise = SWIM,
)
private val FLIPPER = pointsOf(-3f, 7f, 6f, 11f, 15f, 12.4f, 24f, 9.6f, 30f, 3f, 30.6f, -4f, 26f, -9f, 17f, -10.4f, 7f, -8.6f, -3f, -6.4f)
private val FLUKE = mirrored(
    pointsOf(-4f, 1.8f, 1f, 3.6f, 5f, 9f, 9.5f, 16f, 14f, 22.6f, 19.5f, 28.6f, 19.5f, 28.6f, 18f, 20f, 15.4f, 11f, 15.8f, 4.6f, 13f, 0f),
)
private val SADDLE = pointsOf(112f, -21.6f, 104f, -14f, 94f, -10.6f, 84f, -11.6f, 80f, -15f, 88f, -17.6f, 98f, -20f)

/** 눈의 바로 뒤 위에 있는 흰 타원. 앞이 조금 낮다. */
private val EYE_PATCH = points(16) {
    val angle = it / 16f * TAU
    Offset(163.4f + 12.4f * cos(angle) - .8f * sin(angle), -9.4f + 1.6f * cos(angle) + 4.4f * sin(angle))
}

/** 턱에서 옆구리로 올라오는 흰 배. */
private val WHITE_BELLY = pointsOf(
    199.6f, 3.4f, 190f, 5.6f, 176f, 8.6f, 162f, 11.4f, 148f, 15.4f, 132f, 18.4f, 114f, 17.4f, 102f, 13f, 92f, 5f, 82f, -1.4f, 72f, -4f,
    66f, -3f, 70f, 1.6f, 79f, 6.6f, 85f, 12.4f, 76f, 13f, 62f, 9.6f, 50f, 7f, 50f, 8.4f, 62f, 11.6f, 80f, 16.4f, 98f, 20.6f, 116f, 23f,
    134f, 23.4f, 151f, 21.8f, 167f, 18.8f, 180f, 15.2f, 190f, 11.6f, 197.4f, 7.4f,
)
private val MOUTH = pointsOf(199f, 3f, 194f, 4.2f, 186f, 5.6f, 179f, 5f)

/** 범고래. 새끼가 어미 곁에서 같은 몸짓으로 따라 헤엄친다. */
internal val OrcaPicture = SeaCreaturePicture(Rect(-116f, -66f, 116f, 72f), stillAt = 1.7f) { t ->
    moved(radians = -.06f) {
        moved(to = Offset(-46f, 45 + 1.6f * sin(t * .7f)), scale = .4f) { orca(BODY, t * 1.25f + 2, finHeight = 15f) }
        orca(BODY, t, finHeight = 36f)
    }
}

private fun SeaPen.orca(shape: SpineBody, t: Float, finHeight: Float) {
    val body = shape.pose(t)
    val flap = sin(SWIM.beat * t * .5f + .6f) * .2f
    fill(body.fin(149f, 11f, -8f, 1 + flap * .5f, .46f + flap, FLIPPER), Color(0xFF0E1A25))
    tailFluke(body, SWIM.tailTurn(t, .62f), FLUKE, Color(0xFF162634), Color(0xFF2C4456), ridge = Color(0xFF6F93A8))
    val fin = body.shape(dorsalFin(finHeight))
    fill(fin, gradient(Offset(fin[0].x, 0f), Offset(fin[7].x - 4, 0f), Color(0xFF36536A), Color(0xFF101D29)))
    line(fin.first(5), Color(0xFF9CC7DC), width = .9f, alpha = .5f)
    roundBody(body, Color(0xFF304A5E), Color(0xFF1B2C3B), Color(0xFF121E2A), Color(0xFF0D1721))
    fill(body.shape(SADDLE), Color(0xFF8FA8B6), alpha = .5f)
    fill(body.shape(WHITE_BELLY), gradient(body.at(140f, 0f), body.at(140f, 23f), Color(0xFFFFFFFF), Color(0xFFB9D0DA)), alpha = .97f)
    fill(body.back(26f, 196f) { f, x -> lerp(-.72f, -.56f, sin(f * PI.toFloat())) + .05f * sin(x * .08f) }, Color(0xFF6F9AB2), alpha = .16f)
    rimLight(body, 28f, 196f, Color(0xFFC4ECFA), width = 1f, alpha = .55f)
    shimmer(body, t, from = 44f, span = 140f, Color(0xFF79C6E4), alpha = .16f)
    fill(body.shape(EYE_PATCH), Color(0xFFEFF6F8))
    line(body.shape(MOUTH), Color(0xFF0A131B), width = .9f, alpha = .8f)
    eye(body.at(177.4f, -2.6f))
    val near = body.fin(150f, 12f, 12f, .98f + flap * .5f, .5f + flap, FLIPPER)
    fill(near, gradient(near[1], near[5], Color(0xFF2F495C), Color(0xFF0F1B26)))
    line(near.first(5), Color(0xFF9CC7DC), width = .8f, alpha = .45f)
}

/** 검은 살갗에 묻혀 잘 보이지 않는 짙은 갈색 눈. */
private fun SeaPen.eye(at: Offset) {
    dot(at, 1.5f, 1.1f, Color(0xFF2A3B49))
    dot(at, 1f, .9f, Color(0xFF0A0B0D))
    dot(at + Offset(.3f, -.25f), .22f, Color(0xFFC3DAE0), alpha = .55f)
}

private fun dorsalFin(height: Float) = pointsOf(
    136f, -21f, 130f, -30f, 124f, -24 - height * .6f, 117f, -24 - height * .94f, 111f, -24 - height, 111f, -24 - height,
    112.6f, -24 - height * .6f, 113f, -33f, 108f, -20f,
)
