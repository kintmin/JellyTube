package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private const val SNAP_CYCLE_SECONDS = 4.6f
private const val COCK_SECONDS = 2.6f
private const val SNAP_SECONDS = 3.5f

private val DEEP = Color(0xFF4B5D44)
private val SHELL_GREEN = Color(0xFF8F9F63)
private val MIDDLE = pointsOf(46f, -13f, 34f, -17f, 18f, -20f, 0f, -20f, -16f, -17.5f, -31f, -11.5f, -43f, -2.5f, -52f, 8f, -58f, 18f)
private val RADII = floatArrayOf(6f, 10.4f, 13f, 13.4f, 12.6f, 11.4f, 9.8f, 7.8f, 5.4f)
private val SMALL_CLAW_ARM = limb(pointsOf(40f, -9f, 50f, -2f, 57f, 4f), 2.6f, 2.2f)
private val SMALL_CLAW = pointsOf(55f, 0f, 66f, 1f, 75f, 6f, 75f, 6f, 66f, 7.4f, 73f, 10f, 73f, 10f, 63f, 12f, 54f, 8f)
private val BIG_CLAW_ARM = limb(pointsOf(37f, -6f, 46f, 1f, 53f, 4f, 60f, 3f), 4.4f, 5.2f)
private val PALM = pointsOf(
    -3f, -4f, 5f, -12.6f, 17f, -15.4f, 28f, -13f, 32f, -6f, 38f, -1.4f, 46f, 0f, 54f, .6f, 54f, .6f, 49f, 6f, 38f, 11f, 24f, 13.6f,
    10f, 11.6f, 0f, 6f,
)
private val PALM_LIGHT = pointsOf(8f, -7f, 18f, -10.4f, 26f, -8.6f, 24f, -4f, 14f, -3f, 7f, -3.6f)
private val PALM_SHADE = pointsOf(36f, 2f, 45f, 2.6f, 51f, 2.2f, 45f, 6f, 36f, 8.4f)
private val PALM_SPOTS = pointsOf(12f, 3f, 19f, 6f, 25f, 1f, 16f, -1f, 30f, 6f)
private val FINGER = pointsOf(
    27f, -9f, 33f, -14.6f, 43f, -14f, 52f, -9f, 57f, -2.6f, 57f, -2.6f, 50f, -3.6f, 42f, -5.4f, 35f, -4.6f, 28f, -4f,
)
private val FINGER_LIGHT = pointsOf(33f, -12.6f, 42f, -12f, 50f, -8f)
private val FINGER_JOINT = Offset(30f, -7f)
private val SHELL_SPOTS = pointsOf(.12f, -.2f, .2f, .2f, .28f, -.3f, .36f, 0f, .17f, .55f, .32f, .5f)

/** 터진 거품에서 튀는 방울의 방향과 세기. */
private val SPARKS = Random(3).let { random ->
    List(14) { Triple((random.nextFloat() - .5f) * 1.7f, 14 + random.nextFloat() * 40, .6f + random.nextFloat() * 1.9f) }
}

/** 딱총새우. 몇 초마다 큰 집게를 벌렸다가 튕겨 거품을 터뜨린다. */
internal val SnappingShrimpPicture = SeaCreaturePicture(Rect(-84f, -64f, 158f, 64f), stillAt = 1.2f) { t ->
    val inCycle = t % SNAP_CYCLE_SECONDS
    val open = if (inCycle < SNAP_SECONDS) ease((inCycle - COCK_SECONDS) / (SNAP_SECONDS - COCK_SECONDS)) else 0f
    val sinceSnap = inCycle - SNAP_SECONDS
    val kick = if (sinceSnap > 0) exp(-sinceSnap * 5) * 5 else 0f
    moved(to = Offset(-kick, -kick * .3f + sin(t * .8f) * .8f)) {
        val breath = sin(t * 1.4f)
        val body = CurvedBody(breathing(MIDDLE, breath * .28f), RADII)
        feeler(Offset(44f, -14f), angle = -.34f, length = 86f, t)
        feeler(Offset(44f, -13f), angle = -.62f, length = 62f, t + 1)
        walkingLegs(t, isFar = true)
        fill(SMALL_CLAW_ARM, Color(0xFF7A5A42))
        fill(SMALL_CLAW, Color(0xFF8A6548))
        swimmerets(body, t)
        tailFan(body.at(1f, 0f), breath)
        abdomen(body)
        carapace(body)
        walkingLegs(t, isFar = false)
        fill(BIG_CLAW_ARM, gradient(Offset(37f, 0f), Offset(60f, 0f), Color(0xFFA5703F), Color(0xFFC98A4C)))
        val recoil = if (sinceSnap > 0) .12f * exp(-sinceSnap * 9) else 0f
        moved(to = Offset(58f, 2f), radians = -.1f - .1f * open + recoil + .03f * breath) { bigClaw(open) }
    }
    if (sinceSnap > 0) snap(Offset(116f, -8f), sinceSnap)
}

private fun SeaPen.feeler(root: Offset, angle: Float, length: Float, t: Float) = line(
    points(12) {
        val f = it / 11f
        val sway = sin(t * 1.7f - f * 4) * 6 * f * f - 13 * sin(f * PI.toFloat())
        root + polar(angle + f * .5f, length * f) + Offset(0f, sway)
    },
    Color(0xFFB98A5C),
    width = .9f,
    alpha = .95f,
)

private fun SeaPen.walkingLegs(t: Float, isFar: Boolean) = repeat(4) {
    val phase = t * 2.1f + it * 1.5f + if (isFar) PI.toFloat() else 0f
    val forward = if (it < 2) 1 else -1
    val root = Offset(29 - it * 9.2f + if (isFar) 5 else 0, -9f)
    val angle = PI.toFloat() / 2 - forward * (.62f - it % 2 * .22f) + .13f * sin(phase)
    val joints = joints(root, angle, 12f, 0f, 11f, forward * 1.02f + .14f * cos(phase), 13f, -forward * .5f - .1f * sin(phase))
    leg(joints, if (isFar) Color(0xFF6D5140) else Color(0xFFC27A4C), if (isFar) 3.2f else 3.8f, 1.2f)
}

/** 헤엄다리는 뒤에서 앞으로 물결처럼 젓는다. */
private fun SeaPen.swimmerets(body: CurvedBody, t: Float) = repeat(5) {
    val root = body.at(.47f + it * .09f, .86f)
    val angle = 1.72f + .1f * it + .5f * sin(t * 6.4f + it * 1.05f)
    val middle = points(3) { joint -> root + polar(angle + joint * .12f, joint * 7f) }
    fill(limb(middle, 2.8f, 1.7f), Color(0xFFC79A69), alpha = .92f)
}

private fun SeaPen.tailFan(root: Offset, breath: Float) {
    for ((angle, length, width) in TAIL_BLADES) {
        val tip = polar(angle + .05f * breath, length)
        val colors = Brush.linearGradient(listOf(Color(0xFF6F7F52), Color(0xFFB9B27C), Color(0xFFC97A4A)), root, root + tip)
        fill(limb(points(3) { root + tip * (it / 2f) }, 2.4f, width, bend = .5f), colors)
    }
}

private val TAIL_BLADES = listOf(
    Triple(2.62f, 22f, 5.4f),
    Triple(1.62f, 21f, 5.4f),
    Triple(2.36f, 25f, 5f),
    Triple(1.92f, 25f, 5f),
    Triple(2.14f, 24f, 4.4f),
)

/** 배 마디 여섯. 앞 마디가 뒤 마디를 덮으므로 뒤에서부터 그린다. */
private fun SeaPen.abdomen(body: CurvedBody) {
    for (index in 5 downTo 0) {
        val from = .42f + index * .096f
        val to = from + .13f
        val plate = body.back(from, to, steps = 5).apply {
            add(body.at(to + .004f, -.4f))
            add(body.at(to + .006f, .4f))
            add(body.at(to - .02f, 1.12f))
            add(body.at((from + to) / 2, 1.26f))
            add(body.at(from + .01f, 1.05f))
            add(body.at(from - .012f, 0f))
        }
        val shade = Brush.linearGradient(
            0f to DEEP,
            .3f to SHELL_GREEN,
            .75f to Color(0xFFB7BD83),
            1f to Color(0xFFD9CF9F),
            start = body.at(from, -1f),
            end = body.at(from, 1.2f),
        )
        fill(plate, shade)
        line(body.seam(to), Color(0xFFE8DFB4), width = 1.5f, alpha = .6f)
    }
}

private fun SeaPen.carapace(body: CurvedBody) {
    val shell = body.back(0f, .46f, steps = 10).apply {
        add(body.at(.475f, -.3f))
        add(body.at(.47f, .5f))
        add(body.at(.43f, 1.02f))
        for (step in 0..6) add(body.at(lerp(.38f, .06f, step / 6f), 1.08f))
        add(Offset(49f, -8f))
        add(Offset(50f, -13f))
    }
    val shade = Brush.linearGradient(
        0f to DEEP,
        .35f to SHELL_GREEN,
        .8f to Color(0xFFBCC188),
        1f to Color(0xFFE2D7A8),
        start = Offset(12f, -34f),
        end = Offset(8f, -5f),
    )
    fill(shell, shade)
    line(points(4) { body.at(.05f + it * .123f, -.8f) }, Color(0xFFF4F1CF), width = 1.6f, alpha = .38f)
    line(points(4) { body.at(.2f + it * .07f, .9f - .75f * ease(it / 2f)) }, DEEP, width = .9f, alpha = .5f)
    repeat(SHELL_SPOTS.size) { dot(body.at(SHELL_SPOTS[it].x, SHELL_SPOTS[it].y), 1.1f + it % 2 * .4f, DEEP, alpha = .4f) }
    dot(Offset(43.4f, -16.6f), 3.3f, 3f, Color(0xFFCDD096))
    dot(Offset(44.2f, -16.6f), 2f, Color(0xFF15130F))
    dot(Offset(45f, -17.5f), .7f, Color(0xFFFFFFFF))
}

/** 큰 집게. 위쪽 손가락이 관절을 축으로 돈다. */
private fun SeaPen.bigClaw(open: Float) {
    moved(to = FINGER_JOINT, radians = -.98f * open) {
        moved(to = -FINGER_JOINT) {
            fill(FINGER, gradient(Offset(30f, -14f), Offset(52f, 0f), Color(0xFFE19A55), Color(0xFF8D4A2C)))
            line(FINGER_LIGHT, Color(0xFFFFE2B0), width = 1.1f, alpha = .55f)
        }
    }
    val shade = Brush.linearGradient(
        0f to Color(0xFFA9602F),
        .4f to Color(0xFFDC9552),
        1f to Color(0xFFF3CD8D),
        start = Offset(10f, -15f),
        end = Offset(20f, 13f),
    )
    fill(PALM, shade)
    fill(PALM_LIGHT, Color(0xFFFFE9BF), alpha = .3f)
    fill(PALM_SHADE, Color(0xFF7D3F27), alpha = .4f)
    repeat(PALM_SPOTS.size) { dot(PALM_SPOTS[it], 1 + it % 2 * .6f, Color(0xFF8D4A2C), alpha = .5f) }
}

/** 튕긴 자리의 번쩍임과 퍼지는 물결과 방울. */
private fun SeaPen.snap(at: Offset, since: Float) {
    if (since < .2f) glow(at, 26f, Color(0xFFFFF3C0), alpha = 1 - since / .2f)
    repeat(3) {
        val f = (since - it * .12f) / .8f
        if (f <= 0 || f >= 1) return@repeat
        wave(at + Offset(f * 16, 0f), 3 + f * 46, -1.05f, 1.05f, Color(0xFFD9F6FF), 1.5f * (1 - f * .9f), alpha = .6f * (1 - f))
    }
    for ((angle, force, radius) in SPARKS) {
        val flown = polar(angle, force * (1 - exp(-since * 4)))
        dot(at + flown - Offset(0f, since * since * 16), radius * (1 - since / 1.2f), Color(0xFFE9FBFF), alpha = .75f)
    }
}
