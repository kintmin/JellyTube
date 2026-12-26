package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val HOP_SECONDS = 3.4f
private val SIDES = floatArrayOf(-1f, 1f)

private val SHELL = pointsOf(
    0f, -38f, 6.6f, -36.4f, 12f, -30f, 15.4f, -20f, 16.6f, -8f, 16f, 5f, 13.8f, 16f, 11f, 24f, 11.6f, 29f, 11.6f, 29f, 6f, 28f,
    0f, 28.6f, -6f, 28f, -11.6f, 29f, -11.6f, 29f, -11f, 24f, -13.8f, 16f, -16f, 5f, -16.6f, -8f, -15.4f, -20f, -12f, -30f, -6.6f, -36.4f,
)
private val SHELL_LIGHT = pointsOf(-11.6f, -24f, -8f, -31f, -5f, -33f, -8.6f, -24f, -11.4f, -8f, -13f, -8f)
private val OIL = pointsOf(-1.4f, -20f, 3.4f, -15f, 5.2f, -2f, 4.2f, 12f, 1f, 21f, -3f, 13f, -4.6f, -2f, -4f, -14f)
private val OIL_LIGHT = pointsOf(-.8f, -16f, 1.4f, -10f, 1.6f, 0f, .4f, 4f, -1.6f, -2f, -1.8f, -11f)
private val GUT = pointsOf(-7f, -23f, -8.8f, -8f, -7.6f, 8f, -3f, 22f)

/** 몸통 마디의 높이와 반너비. */
private val SEGMENTS = pointsOf(-15f, 16f, -4f, 16.4f, 7f, 15.4f, 16.6f, 13.2f)

/** 요각류. 긴 더듬이를 펴고 떠 있다가 물의 떨림이 닿으면 더듬이를 접으며 톡 튄다. */
internal val CopepodPicture = SeaCreaturePicture(Rect(-92f, -72f, 92f, 86f), stillAt = 1.5f) { t ->
    val sinceHop = t % HOP_SECONDS
    val tuck = if (sinceHop < .5f) ease(sinceHop / .1f) else 1 - ease((sinceHop - .5f) / .65f)
    val rise = if (sinceHop < .5f) ease(sinceHop / .42f) else 1 - ease((sinceHop - .5f) / (HOP_SECONDS - .5f))
    repeat(3) {
        val since = sinceHop - (HOP_SECONDS - 1.5f) - it * .34f
        if (since > 0) {
            val alpha = .4f * min(1f, since * 3) * (1 - since / 1.7f)
            wave(Offset(-150f, 8f), 40 + since * 78, -.5f, .5f, Color(0xFFCDF6FF), width = 1.1f, alpha)
        }
    }
    moved(to = Offset(sin(t * 1.1f) * (1 - tuck) * 1.4f, 10 - 22 * rise), radians = .1f * sin(t * .8f) - .05f) {
        for (side in SIDES) antenna(side, t, tuck)
        for (side in SIDES) feedingLegs(side, t, tuck)
        tail(t)
        glassBody()
    }
}

/** 더듬이. 펴면 몸길이만 하고, 튈 때는 몸을 따라 접힌다. */
private fun SeaPen.antenna(side: Float, t: Float, tuck: Float) {
    var angle = lerp(-.2f, 1.28f, tuck)
    var at = Offset(side * 6, -30f)
    val middle = points(17) { index ->
        if (index > 0) {
            angle += lerp(.034f, .012f, tuck) + .03f * sin(t * 2.6f - index * .5f + side) * (1 - tuck)
            at += Offset(side * cos(angle), sin(angle)) * 4.7f
        }
        at
    }
    lines(Color(0xFFFFD7B8), width = .5f, alpha = .55f) {
        for (index in 2..16) {
            val root = middle[index]
            val length = if (index > 13) 11f else if (index % 3 == 0) 6f else 3.4f
            val out = aside(middle[index - 1], root) * (side * length)
            stroke(root, root + Offset(out.x * .5f + side, out.y * .6f), root + Offset(out.x * .7f + side * 3, out.y))
            stroke(root, root - Offset(out.x * .3f, out.y * .4f), root + Offset(side * 2 - out.x * .4f, out.y * -.62f))
        }
    }
    fill(limb(middle, 1.9f, .5f, bend = .8f), gradient(Offset.Zero, Offset(side * 76, 0f), Color(0xFFFF9F6E), Color(0xFFFFD9A8)))
}

/** 먹이를 모으는 잔다리는 쉬지 않고 떤다. */
private fun SeaPen.feedingLegs(side: Float, t: Float, tuck: Float) = lines(Color(0xFFFFC79A), width = 1f, alpha = .8f) {
    repeat(5) {
        val angle = lerp(.5f + it * .24f, 1.4f, tuck) + .3f * sin(t * 17 + it * 1.1f) * (1 - tuck)
        val root = Offset(side * (12.6f - it * .5f), -19 + it * 5.4f)
        val knee = root + Offset(side * cos(angle) * 8, sin(angle) * 6)
        stroke(root, knee, root + Offset(side * cos(angle + .7f) * 15, sin(angle + .7f) * 13))
    }
}

private fun SeaPen.tail(t: Float) {
    lines(Color(0xFFFFD7B8), width = .7f, alpha = .8f) { for (side in SIDES) tailHairs(side, t) }
    for (side in SIDES) {
        fill(limb(pointsOf(side * 1.6f, 41f, side * 2.6f, 47f, side * 3, 52f), 1.7f, 1.3f), Color(0xFFFFB98A), alpha = .95f)
    }
    for (index in 3 downTo 0) {
        val color = lerp(Color(0xFFFFC79A), Color(0xFFFF9F6E), index / 4f)
        dot(Offset(0f, 29 + index * 4.1f), 4.9f - index * .55f, 2.9f, color, alpha = .92f)
    }
}

private fun Path.tailHairs(side: Float, t: Float) = repeat(5) {
    val root = Offset(side * 2.6f, 51f)
    val angle = PI.toFloat() / 2 - side * (.05f + it * .17f) + .07f * sin(t * 2.4f + it)
    val length = 25 - abs(it - 1.6f) * 4.2f
    stroke(root, root + polar(angle, length / 2), root + polar(angle + .1f * side, length))
}

/** 속이 비치는 몸. 기름주머니와 창자와 근육이 보인다. */
private fun SeaPen.glassBody() {
    val white = Color(0xFFFFFFFF)
    glow(Offset(0f, -4f), 48f, Color(0xFF8FE9FF), alpha = .2f)
    val glass = Brush.horizontalGradient(
        0f to Color(0xEBFFCEAA),
        .3f to Color(0x9ED6F0F6),
        .72f to Color(0x99B2E2EE),
        1f to Color(0xE6FFAA78),
        startX = -16f,
        endX = 16f,
    )
    fill(SHELL, glass)
    fill(OIL, Brush.verticalGradient(listOf(Color(0xFFFFCF6E), Color(0xFFFF8A4C)), -20f, 21f), alpha = .9f)
    fill(OIL_LIGHT, Color(0xFFFFF2C4), alpha = .7f)
    line(GUT, Color(0xFF79B463), width = 1.7f, alpha = .6f)
    lines(white, width = .7f, alpha = .5f) {
        for (index in 0 until SEGMENTS.size) {
            val (y, half) = SEGMENTS[index]
            open(pointsOf(-half, y, half * -.5f, y + 2.6f, 0f, y + 3.4f, half * .5f, y + 2.6f, half, y))
        }
    }
    lines(white, width = .8f, alpha = .38f) { closed(SHELL) }
    fill(SHELL_LIGHT, white, alpha = .5f)
    val eye = Offset(0f, -31.4f)
    dot(eye, 3f, 2.7f, Color(0xFF7A0F1D))
    dot(eye, 2.2f, 2f, Color(0xFFFF3B4A))
    dot(eye - Offset(.7f, .7f), .7f, Color(0xFFFFD9DC))
    glow(eye, 9f, Color(0xFFFF4A55), alpha = .5f)
}
