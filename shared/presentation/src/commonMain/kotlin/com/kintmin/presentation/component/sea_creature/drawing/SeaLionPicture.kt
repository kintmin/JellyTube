package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

private const val PULSE_SECONDS = .72f
private const val PULSES_PER_STROKE = 4

/** 고개를 끄덕일 때 함께 움직이는 목의 길이. */
private const val NECK = 74f
private val SWIM = SwimmingWave(period = PULSE_SECONDS * PULSES_PER_STROKE, waves = .5f, base = .6f, widening = 9f, power = 1.7f)
private val BODY = SpineBody(
    pointsOf(
        14f, -2f, 24f, -5.4f, 36f, -9f, 52f, -14.4f, 70f, -19.6f, 90f, -23.4f, 110f, -24.8f, 128f, -23.8f, 142f, -20.8f, 152f, -17f,
        160f, -15.4f, 166.6f, -17.4f, 172.6f, -21.8f, 180f, -23.6f, 187f, -22.4f, 192.6f, -19.4f, 198f, -17f, 201.2f, -14.6f,
        201.4f, -11.8f, 198f, -9.6f, 191f, -8f, 184.6f, -5f, 178.6f, .2f, 171f, 6.2f, 161f, 11.4f, 147f, 15f, 130f, 17.4f, 112f, 17.4f,
        92f, 14.8f, 72f, 11f, 54f, 7.6f, 38f, 5.2f, 24f, 3.4f, 14f, 1.2f,
    ),
    yaw = -.3f,
    pitch = .14f,
    rise = { behind, t ->
        val near = max(0f, 1 - behind / NECK)
        val nod = 7.4f * sin(t / PULSE_SECONDS * PI.toFloat()).let { it * it }
        SWIM.at(behind, t) + Offset(nod * near * near, nod * 2 * near / NECK)
    },
)
private val FORE_FLIPPER = pointsOf(
    -6f, 7f, 4f, 11f, 14f, 12f, 26f, 10f, 38f, 5f, 48f, -3f, 54f, -11f, 54f, -11f, 46f, -11.4f, 36f, -9f, 24f, -7.6f, 12f, -7.4f,
    2f, -7f, -6f, -6f,
)
private const val FORE_FLIPPER_TIP = 6
private val FAR_HIND_FLIPPER = pointsOf(
    -6f, -1.6f, 4f, -3f, 13f, -5.4f, 22f, -9.4f, 30f, -13f, 30f, -13f, 31f, -9.4f, 33f, -7.6f, 31.6f, -4.6f, 33f, -2.4f, 30.6f, .2f,
    31f, 2.6f, 27f, 4f, 17f, 3.6f, 6f, 2.4f, -6f, 1.4f,
)
private val HIND_FLIPPER = points(FAR_HIND_FLIPPER.size) { Offset(FAR_HIND_FLIPPER[it].x, -FAR_HIND_FLIPPER[it].y) }

/** 뒷지느러미를 세운 각. 눕혀 두면 옆에서 실처럼 가늘게 보인다. */
private const val HIND_ROLL = .95f
private val TOES = listOf(
    pointsOf(2f, 1f, 14f, 2.4f, 27f, 7f),
    pointsOf(2f, 0f, 15f, .4f, 28f, 3f),
    pointsOf(2f, -.6f, 15f, -1.4f, 27f, -1f),
)
private val FINGERS = listOf(pointsOf(12f, 4f, 26f, 1f, 40f, -4f), pointsOf(12f, -1f, 25f, -3f, 38f, -7f))
private val NECK_FOLDS = listOf(pointsOf(160f, -14f, 157f, -6f, 158.6f, 3f), pointsOf(166f, -13f, 163.6f, -6f, 165f, 1f))
private val SHOULDER = pointsOf(142f, 11f, 138f, 3.4f, 129f, 1f, 120f, 4.4f, 115f, 10f)
private val MUZZLE = pointsOf(201f, -14f, 197f, -16.6f, 191f, -17f, 187f, -14f, 190f, -10f, 197f, -9.4f, 201f, -11.4f)
private val MOUTH = pointsOf(199.6f, -10.8f, 194f, -10f, 188f, -10.6f, 184.4f, -12.6f)
private val WHISKERS = pointsOf(196.4f, -12.4f, 194.6f, -11.8f, 193f, -12.8f)
private val EAR = pointsOf(176f, -17.4f, 172f, -18.4f, 168.4f, -15.6f, 168.4f, -15.6f, 172.4f, -15.4f, 176f, -15.8f)

/** 캘리포니아바다사자. 박마다 고개를 끄덕이고, 네 박에 한 번 앞지느러미를 젓는다. */
internal val SeaLionPicture = SeaCreaturePicture(Rect(-116f, -64f, 116f, 76f), stillAt = .4f) { t ->
    moved(to = Offset(0f, 4f), radians = -.04f) {
        val body = BODY.pose(t)
        seaLion(body, t)
        face(body, t)
        beatBubbles(t)
    }
}

private fun SeaPen.seaLion(body: SpineBody.Pose, t: Float) {
    val phase = SWIM.beat * t + .6f
    val sweep = .78f - .3f * cos(phase)
    val droop = .42f + .5f * sin(phase)
    val fur = Color(0xFF21140F)
    val far = body.fin(130f, 10f, -8f, sweep, droop, FORE_FLIPPER)
    fill(far, gradient(far[1], far[FORE_FLIPPER_TIP], Color(0xFF33231D), Color(0xFF241815)))
    val kick = SWIM.tailTurn(t, .5f)
    fill(body.fluke(20f, kick + .1f, FAR_HIND_FLIPPER, HIND_ROLL), Color(0xFF2C1D18))
    val hind = body.fluke(20f, kick - .12f, HIND_FLIPPER, HIND_ROLL)
    fill(hind, gradient(hind[0], hind[4], Color(0xFF5C4133), Color(0xFF38261F)))
    line(hind.first(5), Color(0xFFC99A78), width = .7f, alpha = .4f)
    lines(Color(0xFF1B0F0B), width = .7f, alpha = .35f) { TOES.forEach { open(body.fluke(20f, kick - .12f, it, HIND_ROLL)) } }

    roundBody(body, Color(0xFF3A2820), Color(0xFF614536), Color(0xFF8D6A52), Color(0xFFC29B7C), widest = 112f)
    fill(body.belly(26f, 176f) { f, x -> lerp(.5f, .3f, ease(f)) + .06f * sin(x * .09f) }, Color(0xFFD8B392), alpha = .28f)
    fill(body.back(20f, 192f) { f, x -> lerp(-.5f, -.36f, sin(f * PI.toFloat())) + .06f * sin(x * .08f) }, fur, alpha = .36f)
    lines(Color(0xFFF0CBA9), width = .6f, alpha = .2f) {
        repeat(26) {
            val x = 36 + it * 37.7f % 118
            val v = -.55f + it * .391f % 1 * 1.1f
            stroke(body.skin(x + 9, v - .02f), body.skin(x + 4, v), body.skin(x - 1, v + .05f))
        }
    }
    rimLight(body, 28f, 194f, Color(0xFFFFE6CC), width = .9f)
    shimmer(body, t, from = 44f, span = 116f, Color(0xFFFFD2A4), alpha = .14f)
    lines(fur, width = .9f, alpha = .26f) { NECK_FOLDS.forEach { open(body.shape(it)) } }
    line(body.shape(SHOULDER), fur, width = 1.2f, alpha = .26f)

    val near = body.fin(131f, 12f, 13f, sweep, droop + .06f, FORE_FLIPPER)
    fill(near, gradient(near[1], near[FORE_FLIPPER_TIP], Color(0xFF7A5A47), Color(0xFF3A2820)))
    line(near.first(FORE_FLIPPER_TIP + 1), Color(0xFFF2CAA6), width = .9f, alpha = .5f)
    lines(fur, width = .8f, alpha = .3f) { FINGERS.forEach { open(body.fin(131f, 12f, 13f, sweep, droop + .06f, it)) } }
}

private fun SeaPen.face(body: SpineBody.Pose, t: Float) {
    val dark = Color(0xFF1B0F0B)
    fill(body.shape(MUZZLE), Color(0xFFB98C6C), alpha = .5f)
    line(body.shape(MOUTH), dark, width = 1f, alpha = .8f)
    dot(body.nose, 1.8f, 1.4f, Color(0xFF150B08))
    val whiskers = body.shape(WHISKERS)
    lines(Color(0xFFFFE9D2), width = .45f, alpha = .7f) {
        for (index in 0 until whiskers.size) for (pair in 0..1) {
            val angle = 2.2f + index * .22f + pair * .26f + .08f * sin(t * 2.4f + index)
            val length = 13f - pair * 2
            stroke(whiskers[index], whiskers[index] + polar(angle, length * .46f), whiskers[index] + polar(angle + .25f, length))
        }
    }
    val eye = body.at(187.6f, -17f)
    dot(eye, 2.9f, 2.6f, Color(0xFF1F120D))
    dot(eye, 2.2f, Color(0xFF090504))
    dot(eye + Offset(.7f, -.7f), .7f, Color(0xFFFFFFFF))
    fill(body.shape(EAR), Color(0xFF2A1A14), alpha = .95f)
}

private val SpineBody.Pose.nose: Offset get() = at(200.4f, -14.4f)

/** 박마다 콧김이 방울로 나온다. 첫 박의 방울이 크다. 방울은 나온 자리에 두고 가므로 그때의 코에서 센다. */
private fun SeaPen.beatBubbles(t: Float) {
    val pulse = (t / PULSE_SECONDS).toInt()
    for (beat in max(0, pulse - 4)..pulse) {
        val bornAt = beat * PULSE_SECONDS
        val since = t - bornAt
        val f = since / (PULSE_SECONDS * 5)
        val radius = (if (beat % PULSES_PER_STROKE == 0) 3f else 1.7f) * (.6f + f * .6f) * (1 - f * f)
        val drift = Offset(4 * (1 - exp(-since * 5)) - since * 11 + sin(since * 3.4f + beat * 2) * 1.8f, -2 - since * 12)
        dot(BODY.pose(bornAt).nose + drift, radius, Color(0xFFE6F8FF), alpha = .62f)
    }
}
