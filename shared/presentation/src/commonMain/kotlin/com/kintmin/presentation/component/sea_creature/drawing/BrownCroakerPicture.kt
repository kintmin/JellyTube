package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private val SWIM = SwimmingWave(period = 2.3f, waves = .86f, base = 1f, widening = 15f, power = 1.9f)
private val BODY = SpineBody(
    pointsOf(
        18f, -4.4f, 30f, -5.8f, 44f, -8.2f, 60f, -12f, 80f, -17f, 100f, -21f, 120f, -23.4f, 138f, -23.6f, 154f, -21.8f, 168f, -18.4f,
        180f, -13.8f, 190f, -8.4f, 196.6f, -3.4f, 200f, .8f, 200f, 4f, 196f, 8.2f, 188f, 11.8f, 176f, 15.4f, 160f, 18.4f, 142f, 20f,
        122f, 19.8f, 102f, 17.8f, 84f, 14.6f, 66f, 10.8f, 50f, 7.8f, 34f, 5.6f, 18f, 4.2f,
    ),
    yaw = -.4f,
    pitch = .15f,
    sway = SWIM,
)
private val PECTORAL_FIN = pointsOf(
    -2f, 4.4f, 6f, 6f, 16f, 5.6f, 27f, 1.6f, 34f, -5f, 34f, -5f, 25f, -6.4f, 14f, -6.6f, 5f, -5.6f, -2f, -3.6f,
)
private val TAIL = pointsOf(
    26f, -5f, 15f, -8.8f, 4f, -12.4f, -6f, -13f, -12f, -8f, -16.6f, 0f, -16.6f, 0f, -12f, 8f, -6f, 13f, 4f, 12.4f, 15f, 8.8f, 26f, 5f,
)
private val MOUTH = pointsOf(199.4f, 2.4f, 194f, 4.8f, 187f, 7f, 181.6f, 6.4f)
private val GILL = pointsOf(170f, -14f, 164.6f, -6f, 163.6f, 3f, 167f, 11f, 173f, 14f)

private const val DRUM_CYCLE_SECONDS = 3.2f

/** 부레를 울리는 때. */
private val DRUM = floatArrayOf(.5f, .86f, 1.22f, 1.4f, 1.58f)

/** 뒤따르는 물고기. [answer] 만큼 늦게 북소리를 받고, 멀수록([distance]) 물빛에 잠긴다. */
private class Follower(val at: Offset, val scale: Float, val answer: Float, val distance: Float)

private val FOLLOWERS = listOf(
    Follower(Offset(-74f, -46f), .36f, answer = .5f, distance = .62f),
    Follower(Offset(64f, -50f), .3f, answer = .75f, distance = .68f),
    Follower(Offset(-6f, -58f), .26f, answer = 1f, distance = .74f),
    Follower(Offset(-72f, 45f), .42f, answer = .62f, distance = .5f),
    Follower(Offset(78f, 48f), .34f, answer = .88f, distance = .6f),
)

/** 민어. 부레를 두드리면 몸속이 북처럼 울리고, 뒤따르는 무리가 차례로 받는다. */
internal val BrownCroakerPicture = SeaCreaturePicture(Rect(-116f, -76f, 116f, 72f), stillAt = 3.1f) { t ->
    val sinceCycle = t % DRUM_CYCLE_SECONDS
    moved(radians = -.03f) {
        FOLLOWERS.forEachIndexed { index, follower ->
            moved(follower.at, scale = follower.scale) {
                follower(BODY.pose(t * 1.1f + index * 1.3f), t, follower.distance, ringing(sinceCycle - follower.answer))
            }
        }
        val body = BODY.pose(t)
        leader(body, t)
        val bladder = body.at(112f, 0f)
        glow(bladder, 40f, Color(0xFFFFCF6E), alpha = .75f * ringing(sinceCycle))
        for (beat in DRUM) {
            val f = (sinceCycle - beat) / .9f
            if (f <= 0 || f >= 1) continue
            for (up in floatArrayOf(-PI.toFloat() / 2, PI.toFloat() / 2)) {
                wave(bladder, 22 + f * 34, up - .5f, up + .5f, Color(0xFFFFE6AE), width = 1.3f, alpha = .5f * (1 - f))
            }
        }
    }
}

private fun ringing(sinceCycle: Float): Float = DRUM.maxOf { if (sinceCycle > it) exp((it - sinceCycle) * 7) else 0f }

private fun SeaPen.follower(body: SpineBody.Pose, t: Float, distance: Float, ringing: Float) {
    fun hazy(color: Color) = lerp(color, Color(0xFF1C5A7A), distance)
    val web = hazy(Color(0xFF7B8890))
    fill(body.tailFan(22f, SWIM.tailTurn(t, .55f), TAIL), web)
    fins(body, t).forEach { fill(it.outline(), web) }
    roundBody(body, hazy(Color(0xFF4A5963)), hazy(Color(0xFF7D8E97)), hazy(Color(0xFFA5B3B8)), hazy(Color(0xFFDFE5E2)), widest = 130f)
    dot(body.at(182f, -5f), 3f, hazy(Color(0xFF0F1A22)))
    glow(body.at(112f, 0f), 44f, Color(0xFFFFD98A), alpha = .5f * ringing)
}

private fun fins(body: SpineBody.Pose, t: Float): List<EdgeFin> = listOf(
    body.edgeFin(t, 146f, 112f, isBack = true, rays = 10, lean = .45f, ripple = 1.6f) { 17 * sin(it.pow(.62f) * PI.toFloat()) },
    body.edgeFin(t, 111f, 36f, isBack = true, rays = 18, lean = .4f, ripple = 1.6f) { 9.6f * min(1f, min(it * 6, (1 - it) * 4)) },
    body.edgeFin(t, 82f, 62f, isBack = false, rays = 7, lean = .5f, ripple = 1.6f) { 12.6f * sin(it.pow(.6f) * PI.toFloat()) },
    body.edgeFin(t, 142f, 130f, isBack = false, rays = 5, lean = .65f, ripple = 1.6f) { 15 * sin(it.pow(.5f) * PI.toFloat()) },
)

private fun SeaPen.leader(body: SpineBody.Pose, t: Float) {
    val row = sin(t * 2.3f) * .2f
    val ray = Color(0xFFE8DCC2)
    fill(body.fin(150f, 6f, -9f, .96f - row, .24f - row, PECTORAL_FIN), Color(0xFF4F5A62), alpha = .85f)
    fins(body, t).forEach { fin ->
        fill(fin.outline(), Color(0xFF8B8A84), alpha = .88f)
        lines(ray, width = .6f, alpha = .42f) { fin.forEachRay { root, tip -> stroke(root, (root + tip) / 2f, tip) } }
    }
    val turn = SWIM.tailTurn(t, .55f)
    val tail = body.tailFan(22f, turn, TAIL)
    fill(tail, gradient(Offset(tail[0].x, 0f), Offset(tail[5].x, 0f), Color(0xFF6F7A80), Color(0xFFA39A8A)))
    lines(ray, width = .6f, alpha = .45f) {
        for (y in -3..3) open(body.tailFan(22f, turn, pointsOf(22f, y * 1.2f, 8f, y * 2.5f, -8f, y * 2.8f)))
    }

    roundBody(body, Color(0xFF3F4D57), Color(0xFF7C8D95), Color(0xFFBBC4C2), Color(0xFFFAF4E4), widest = 140f)
    fill(body.back(22f, 196f) { f, x -> lerp(-.5f, -.34f, f) + .05f * sin(x * .14f) }, Color(0xFF24323D), alpha = .34f)
    lines(Color(0xFFF3F7F4), width = .55f, alpha = .3f) {
        for (row in 0..6) repeat(24) {
            val x = lerp(44f, 164f, it / 23f) + row % 2 * 2.6f
            val v = lerp(-.78f, .42f, row / 6f)
            stroke(body.skin(x + 2.2f, v - .1f), body.skin(x, v), body.skin(x + 2.2f, v + .1f))
        }
    }
    fill(body.belly(32f, 192f) { _, x -> .5f + .05f * sin(x * .09f) }, Color(0xFFFFFAF0), alpha = .34f)
    turnShade(body, light = Color(0xFFFFFAEC), shade = Color(0xFF08121E))
    rimLight(body, 30f, 194f, Color(0xFFE6F6FA))

    val dark = Color(0xFF27323B)
    line(body.shape(MOUTH), dark, width = 1f, alpha = .8f)
    line(body.shape(GILL), dark, width = 1f, alpha = .4f)
    val eye = body.at(183f, -5.6f)
    dot(eye, 4.4f, Color(0xFF33424C))
    dot(eye, 3.6f, Color(0xFFE6D9A8))
    dot(eye + Offset(.3f, 0f), 2.35f, Color(0xFF0C1218))
    dot(eye + Offset(1.1f, -1f), .75f, Color(0xFFFFFFFF))
    val near = body.fin(152f, 7f, 13f, .94f + row, .4f + row, PECTORAL_FIN)
    fill(near, gradient(Offset(near[0].x, 0f), Offset(near[4].x, 0f), Color(0xFF69767D), Color(0xFFB5AB98)), alpha = .95f)
    lines(Color(0xFFF6ECD4), width = .6f, alpha = .5f) {
        for (y in floatArrayOf(-3.6f, -1.4f, 1f, 3.4f)) {
            open(body.fin(152f, 7f, 13f, .94f + row, .4f + row, pointsOf(2f, y * .7f, 16f, y, 28f, y * .3f - 2)))
        }
    }
}
