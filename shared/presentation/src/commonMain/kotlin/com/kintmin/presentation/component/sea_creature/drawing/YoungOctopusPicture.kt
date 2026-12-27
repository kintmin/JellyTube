package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** 팔 하나. [angle] 로 뻗어 [curl] 만큼 말린다. */
private class Arm(val root: Offset, val angle: Float, val length: Float, val curl: Float)

private const val ARM_JOINTS = 22
private const val ARM_TIP = .7f
private const val ARM_TAPER = .62f

private val FAR_ARMS = listOf(
    Arm(Offset(-15f, 20f), 2.5f, 74f, 2.3f),
    Arm(Offset(-7f, 24f), 2.02f, 66f, -2.6f),
    Arm(Offset(8f, 24f), 1.16f, 66f, 2.5f),
    Arm(Offset(16f, 20f), .62f, 72f, -2.2f),
)
private val NEAR_ARMS = listOf(
    Arm(Offset(-19f, 17f), 2.86f, 84f, 3.3f),
    Arm(Offset(-11f, 24f), 2.2f, 88f, 2.7f),
    Arm(Offset(12f, 24f), .98f, 90f, -2.9f),
    Arm(Offset(20f, 17f), .26f, 86f, -3.4f),
)

/** 팔 사이의 막. */
private val WEB = pointsOf(-24f, 10f, -32f, 24f, -22f, 34f, -8f, 38f, 6f, 38f, 22f, 35f, 33f, 25f, 25f, 10f, 0f, 2f)
private val HEAD = pointsOf(
    -27f, -8f, -29f, 4f, -25f, 16f, -13f, 25f, 0f, 27f, 14f, 25f, 26f, 16f, 29f, 4f, 26f, -8f, 12f, -16f, -13f, -16f,
)

/** 색소 세포의 자리(반지름 1 인 원 안)와 크기. */
private val FRECKLES = freckles(seed = 21, count = 64)
private val HEAD_FRECKLES = freckles(seed = 4, count = 22)

private fun freckles(seed: Int, count: Int) = Random(seed).let { random ->
    List(count) { polar(random.nextFloat() * TAU, sqrt(random.nextFloat()) * .92f) to random.nextFloat() }
}

/** 붉은 기가 천천히 도는 살갗. [low] 는 머리 아래쪽 빛이고, 팔이 이 빛에서 시작해야 머리에서 뻗어 나온 것으로 보인다. */
private class Skin(blush: Float) {
    val base = lerp(Color(0xFFE4683F), Color(0xFFD2475A), blush)
    val dark = lerp(Color(0xFFA63D2C), Color(0xFF8E2848), blush)
    val pale = lerp(Color(0xFFFFB287), Color(0xFFFF9FA8), blush)
    val low = lerp(base, dark, .3f)
}

/** 어린 문어. 팔 여덟이 저마다 따로 꿈틀거리고, 숨 쉬는 대로 몸이 부풀며 살갗의 빛이 바뀐다. */
internal val YoungOctopusPicture = SeaCreaturePicture(Rect(-112f, -86f, 112f, 100f), stillAt = .4f) { t ->
    val skin = Skin(blush = .5f + .5f * sin(t * .45f))
    moved(to = Offset(0f, sin(t * .95f) * 1.6f)) {
        FAR_ARMS.forEachIndexed { index, arm ->
            val tip = lerp(skin.dark, skin.pale, .12f)
            arm(middleOf(arm, index, t), 5.4f, arm.curl.sign, skin.dark, tip, skin.pale, lerp(skin.dark, Color(0xFFFFD9C4), .4f), .5f)
        }
        fill(WEB, skin.dark, alpha = .95f)
        mantle(t, skin)
        fill(HEAD, Brush.verticalGradient(listOf(skin.base, skin.low), -16f, 18f))
        colorCells(HEAD_FRECKLES, Offset(0f, 9f), Offset(19f, 13f), t, skin)
        eyes(t, skin)
        NEAR_ARMS.forEachIndexed { index, arm ->
            val tip = lerp(skin.base, skin.pale, .34f)
            arm(middleOf(arm, index + FAR_ARMS.size, t), 7.2f, arm.curl.sign, skin.low, tip, skin.pale, Color(0xFFFFE0CC), 1f)
        }
    }
}

/** 말린 정도에 물결을 더한 팔의 가운데 선. */
private fun middleOf(arm: Arm, index: Int, t: Float): Points {
    var angle = arm.angle + .1f * sin(t * .9f + index * 1.3f)
    var at = arm.root
    return points(ARM_JOINTS + 1) { joint ->
        if (joint > 0) {
            val f = joint / ARM_JOINTS.toFloat()
            val writhing = 1.9f * (.25f + .75f * f) * cos(t * 1.25f + index * 1.9f - f * 5.2f)
            angle += (arm.curl * 2.1f * f.pow(1.5f) + writhing) / ARM_JOINTS
            at += polar(angle, arm.length / ARM_JOINTS)
        }
        at
    }
}

/** 굵기가 [width] 에서 줄어드는 팔. 빨판은 팔이 말리는 [inside] 쪽에, 빛은 바깥쪽에 있다. */
private fun SeaPen.arm(
    middle: Points,
    width: Float,
    inside: Float,
    root: Color,
    tip: Color,
    light: Color,
    sucker: Color,
    alpha: Float,
) {
    fun widthAt(joint: Float) = lerp(width, ARM_TIP, (joint / ARM_JOINTS).pow(ARM_TAPER))
    fill(limb(middle, width, ARM_TIP, ARM_TAPER), gradient(middle[0], middle[14], root, tip))
    for (step in 6 until 42) {
        val joint = step / 2
        val at = if (step % 2 == 0) middle[joint] else (middle[joint] + middle[joint + 1]) / 2f
        val wide = widthAt(step / 2f)
        dot(at + aside(middle[joint], middle[joint + 1]) * (inside * wide * .62f), wide * .27f, sucker, alpha)
    }
    val shine = points(18) { middle[it] - aside(middle[it], middle[it + 1]) * (inside * widthAt(it.toFloat()) * .5f) }
    line(shine, light, width = .8f, alpha = alpha * .5f)
}

/** 외투막은 숨을 쉬며 부풀고 오므라든다. */
private fun SeaPen.mantle(t: Float, skin: Skin) {
    val breath = (.5f + .5f * sin(t * 1.9f)).pow(2)
    val width = 30 + 2.6f * breath
    val height = 39 + 1.8f * breath
    moved(to = Offset(-9f, -38f), radians = -.2f + .05f * sin(t * .7f)) {
        val shape = points(28) {
            val angle = it / 28f * TAU
            val bulge = 1 + .1f * sin(angle) - .05f * cos(angle * 2)
            Offset(cos(angle) * width * bulge * (1 - .13f * sin(angle)), sin(angle) * height)
        }
        val light = Brush.radialGradient(
            listOf(skin.pale, skin.base, lerp(skin.base, skin.dark, .85f)),
            center = Offset(12f, -15f),
            radius = 70f,
        )
        fill(shape, light)
        colorCells(FRECKLES, Offset.Zero, Offset(width, height) * .84f, t, skin)
        val shine = points(28) {
            val angle = if (it < 14) -2.3f + it / 13f * 1.5f else -.8f - (it - 14) / 13f * 1.5f
            val inset = if (it < 14) .76f else .63f
            Offset(4 + cos(angle) * width * inset, sin(angle) * height * inset)
        }
        fill(shine, Color(0xFFFFF1E6), alpha = .24f)
    }
}

/** 색소 세포가 커졌다 작아졌다 하며 물결처럼 번진다. */
private fun SeaPen.colorCells(cells: List<Pair<Offset, Float>>, center: Offset, reach: Offset, t: Float, skin: Skin) {
    for ((at, size) in cells) {
        val swell = .5f + .5f * sin(t * 1.6f - at.y * 3 + size * 5)
        dot(center + Offset(at.x * reach.x, at.y * reach.y), .5f + size * 1.2f + swell * 1.1f, skin.dark, alpha = .4f)
    }
}

/** 눈은 좌우로 솟아 있고 눈동자는 가로로 가늘다. 눈꺼풀이 위를 조금 덮고, 가끔 깜박인다. */
private fun SeaPen.eyes(t: Float, skin: Skin) {
    val shut = max(0f, 1 - abs((t + .6f) % 4.3f - 4) / .11f)
    val brow = lerp(skin.base, skin.pale, .3f)
    for (x in floatArrayOf(-19f, 19f)) moved(to = Offset(x, -7f)) {
        dot(Offset(0f, -1f), 10.6f, 10.2f, brow)
        dot(Offset.Zero, EYE + .7f, skin.dark, alpha = .55f)
        dot(Offset.Zero, EYE, Brush.verticalGradient(listOf(Color(0xFF9A6540), Color(0xFFD9AC75)), -EYE, EYE))
        moved(to = Offset(sin(t * .6f) * .9f, .5f)) { fill(PUPIL, Color(0xFF22131A)) }
        val lid = lidEdge(shut)
        fill(eyelid(lid), brow)
        line(lid, skin.dark, width = .9f, alpha = .6f)
    }
}

private const val EYE = 7f
private val PUPIL = pointsOf(-4.9f, -1.3f, -4.9f, -1.3f, 0f, -2f, 4.9f, -1.3f, 4.9f, -1.3f, 4.6f, 1.5f, 0f, 2.1f, -4.6f, 1.5f)

/** 눈꺼풀의 아래 끝. 떴을 때는 위로 둥글고, [shut] 이 1 이면 눈 아래까지 내려온다. */
private fun lidEdge(shut: Float): Points {
    val side = lerp(-2.2f, 3f, shut)
    val width = sqrt(EYE * EYE - side * side) + .7f
    return pointsOf(-width, side, width * -.55f, lerp(-5.2f, 6.4f, shut), width * .55f, lerp(-5.2f, 6.4f, shut), width, side)
}

private fun eyelid(edge: Points) = Points().apply {
    val side = asin(edge[0].y / EYE)
    repeat(10) { add(polar(lerp(-PI.toFloat() - side, side, it / 9f), EYE + 1.2f)) }
    addReversed(edge)
}
