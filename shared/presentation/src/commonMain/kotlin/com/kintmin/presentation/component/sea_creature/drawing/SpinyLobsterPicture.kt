package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private const val BOW_CYCLE_SECONDS = 5.2f
private const val BOW_FROM = 2.2f
private const val BOW_SECONDS = 1.8f

private val DEEP = Color(0xFF5A1C1C)
private val RED = Color(0xFFA53B2A)
private val WARM = Color(0xFFDD7A45)
private val CREAM = Color(0xFFFFDFB0)
private val FAR_RED = Color(0xFF7C2C22)
private val SPIKE = Color(0xFFF3A866)

private val MIDDLE = pointsOf(50f, -10f, 36f, -14f, 17f, -16.6f, -3f, -17.4f, -22f, -16f, -40f, -11.6f, -56f, -4.6f, -69f, 4f, -78f, 13.4f)
private val RADII = floatArrayOf(8f, 13.4f, 16.8f, 17f, 14.2f, 12.8f, 11f, 9f, 6.6f)
private val BROW_HORN = pointsOf(37f, -25f, 43f, -29f, 51f, -35f, 58.6f, -38f, 58.6f, -38f, 53f, -30f, 46f, -23.6f, 40f, -21f)
private val EYE_STALK = limb(pointsOf(46f, -20f, 51f, -23f, 54f, -24.4f), 2.6f, 2.4f)

/** 더듬이가 문지르는 눈 아래의 줄. */
private val STRING = pointsOf(50f, -14f, 56f, -15.6f, 62f, -17f)

/** 닭새우. 몇 초마다 굵은 더듬이의 밑동을 눈 아래 줄에 문질러 소리를 낸다. */
internal val SpinyLobsterPicture = SeaCreaturePicture(Rect(-114f, -98f, 104f, 52f), stillAt = 1.4f) { t ->
    val bowed = (t % BOW_CYCLE_SECONDS - BOW_FROM) / BOW_SECONDS
    val bow = if (bowed > 0 && bowed < 1) sin(bowed * PI.toFloat()) else 0f
    val stroke = -bow * .12f + bow * sin(t * 30) * .07f
    moved(to = Offset(0f, 6 + sin(t * .8f) * .8f)) {
        val breath = sin(t * 1.3f)
        val body = CurvedBody(breathing(MIDDLE, breath * .3f), RADII)
        horn(Offset(49f, -15f), angle = -.7f + stroke, t + 1.1f, isFar = true)
        walkingLegs(t, isFar = true)
        tailFan(body.at(1f, 0f), breath)
        abdomen(body)
        carapace(body)
        spikes(body)
        walkingLegs(t, isFar = false)
        fill(BROW_HORN, gradient(Offset(38f, -23f), Offset(58f, -37f), RED, Color(0xFFFFD49A)))
        fill(EYE_STALK, RED)
        dot(Offset(55.4f, -25f), 4f, Color(0xFF1A0D0F))
        dot(Offset(56.6f, -26.4f), 1.2f, Color(0xFFFFFFFF))
        horn(Offset(52f, -8f), angle = -.42f + stroke, t, isFar = false)
        line(STRING, CREAM, width = 1.6f, alpha = .4f + .5f * bow)
        feelers(t)
        if (bow > 0) repeat(3) {
            val f = (t * 1.5f + it / 3f) % 1
            wave(Offset(64f, -12f), 8 + f * 30, -.75f, .55f, Color(0xFFFFE2B0), width = 1.5f, alpha = .7f * bow * (1 - f))
        }
    }
}

/** 채찍 같은 더듬이. 밑동 세 마디가 굵고, 끝은 등 위로 휘어 넘어간다. */
private fun SeaPen.horn(root: Offset, angle: Float, t: Float, isFar: Boolean) {
    val base = joints(root, angle, 9f, 0f, 9f, -.2f, 8f, -.26f)
    val thickness = if (isFar) 2.6f else 3.1f
    var heading = angle - .5f
    var at = base[3]
    val whip = points(23) {
        if (it > 0) {
            heading += -.2f + .16f * it / 22 + .02f * sin(t * 1.5f - it * .22f)
            at += polar(heading, 6.6f)
        }
        at
    }
    val color = if (isFar) FAR_RED else Color(0xFFB24A30)
    fill(limb(whip, thickness, .5f, bend = .8f), gradient(whip[0], whip[20], color, if (isFar) Color(0xFFA8553A) else Color(0xFFE79A5E)))
    fill(limb(base, thickness * 1.6f, thickness * 1.15f), if (isFar) FAR_RED else RED)
    lines(CREAM, width = .6f, alpha = if (isFar) .22f else .42f) {
        for (index in 1..18) {
            val edge = aside(whip[index], whip[index + 1])
            val width = lerp(thickness, .5f, (index / 22f).pow(.8f))
            stroke(whip[index] + edge * width, whip[index], whip[index] - edge * (width + 1))
        }
    }
    if (!isFar) for (index in 1..3) dot(base[index], 1.6f, SPIKE, alpha = .9f)
}

private fun SeaPen.walkingLegs(t: Float, isFar: Boolean) = repeat(5) {
    val phase = t * 1.9f + it * 1.3f + if (isFar) PI.toFloat() else 0f
    val forward = if (it < 2) 1 else -1
    val root = Offset(33f - it * 10 + if (isFar) 5 else 0, -6f)
    val angle = PI.toFloat() / 2 - forward * (.7f - it % 3 * .16f) + .12f * sin(phase)
    val joints = joints(root, angle, 14f, 0f, 15f, forward * 1.05f + .13f * cos(phase), 15f, -forward * .52f - .1f * sin(phase))
    leg(joints, if (isFar) Color(0xFF6B2A22) else Color(0xFFC25A38), if (isFar) 3.6f else 4.4f, 1.3f)
}

private val TAIL_BLADES = listOf(
    Triple(3.2f, 27f, 7f),
    Triple(1.98f, 25f, 7f),
    Triple(2.9f, 31f, 6.6f),
    Triple(2.3f, 30f, 6.6f),
    Triple(2.6f, 31f, 6f),
)

private fun SeaPen.tailFan(root: Offset, breath: Float) {
    for ((angle, length, width) in TAIL_BLADES) {
        val tip = polar(angle + .05f * breath, length)
        val colors = Brush.linearGradient(listOf(FAR_RED, Color(0xFFC9603A), Color(0xFFF0B071)), root, root + tip)
        fill(limb(points(3) { root + tip * (it / 2f) }, 3f, width, bend = .5f), colors)
        line(points(3) { root + tip * (.3f + it * .35f) }, DEEP, width = .8f, alpha = .45f)
    }
}

/** 배 마디 여섯. 앞 마디가 뒤 마디를 덮으므로 뒤에서부터 그린다. 마디 끝은 가시로 뾰족하다. */
private fun SeaPen.abdomen(body: CurvedBody) {
    for (index in 5 downTo 0) {
        val from = .4f + index * .1f
        val to = from + .135f
        val plate = body.back(from, to, steps = 5).apply {
            add(body.at(to + .004f, -.4f))
            add(body.at(to + .006f, .4f))
            add(body.at(to + .03f, 1.02f))
            repeat(2) { add(body.at(to + .05f, 1.5f)) }
            add(body.at(from + .05f, 1.2f))
            add(body.at(from + .01f, 1.02f))
            add(body.at(from - .012f, 0f))
        }
        fill(plate, armor(body.at(from, -1f), body.at(from, 1.2f)))
        line(body.seam(to), CREAM, width = 1.2f, alpha = .55f)
        repeat(6) { dot(body.at(to - .036f, lerp(-.7f, .7f, it / 5f)), .9f, CREAM, alpha = .75f) }
    }
}

private fun SeaPen.carapace(body: CurvedBody) {
    val shell = body.back(0f, .44f, steps = 10).apply {
        add(body.at(.46f, -.4f))
        add(body.at(.462f, .5f))
        add(body.at(.43f, 1.04f))
        for (step in 0..6) add(body.at(lerp(.38f, .06f, step / 6f), 1.06f))
        add(Offset(57f, -4f))
        add(Offset(57f, -12f))
    }
    fill(shell, armor(Offset(14f, -34f), Offset(9f, 1f)))
    val groove = points(5) { body.at(.27f - .14f * (it / 4f).pow(2.4f), lerp(-1f, .84f, it / 4f)) }
    line(groove, DEEP, width = 1.6f, alpha = .55f)
    line(points(3) { body.at(.28f - it * .009f, -.96f + it * .51f) }, CREAM, width = .8f, alpha = .35f)
}

private fun armor(back: Offset, belly: Offset): Brush =
    Brush.linearGradient(0f to DEEP, .3f to RED, .75f to WARM, 1f to Color(0xFFF7CA90), start = back, end = belly)

private class Spike(val s: Float, val v: Float, val length: Float)

private val SPIKES = List(28) { index ->
    val row = index / 7
    val place = index % 7 + row % 2 * .5f
    Spike(lerp(.04f, .37f, place / 6.6f), lerp(-.86f, .52f, row / 3f), 2.6f + index * 5 % 7 * .26f)
} + List(6) { Spike(.07f + it * .058f, v = -.98f, length = 4f) }

/** 등에 난 가시. 끝은 모두 앞을 본다. */
private fun SeaPen.spikes(body: CurvedBody) {
    val rear = points(SPIKES.size) { SPIKES[it].run { body.at(s + .016f, v) } }
    val front = points(SPIKES.size) { SPIKES[it].run { body.at(s - .016f, v) } }
    val tip = points(SPIKES.size) { SPIKES[it].run { body.at(s - .03f - length * .008f, v - .16f - length * .02f) } }
    fill(SPIKE, alpha = .95f) { repeat(SPIKES.size) { triangle(rear[it], front[it], tip[it]) } }
    fill(DEEP, alpha = .4f) { repeat(SPIKES.size) { triangle(rear[it], tip[it], (rear[it] + front[it]) / 2f) } }
}

private fun SeaPen.feelers(t: Float) = repeat(2) { pair ->
    val feeler = points(10) {
        val f = it / 9f
        Offset(58f, -9 - 6 * sin(f * PI.toFloat())) + polar(.16f - pair * .34f + .1f * sin(t * 2.3f + pair * 2 - f * 3), 38 * f)
    }
    line(feeler, Color(0xFFF0B071), width = .9f, alpha = .85f)
}
