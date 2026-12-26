package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.sin

private val SWIM = SwimmingWave(period = 5.2f, waves = .6f, base = .8f, widening = 11f, power = 2.3f)
private val BODY = SpineBody(
    pointsOf(
        22f, -2.6f, 34f, -4.4f, 46f, -5.9f, 53f, -6.9f, 55.4f, -8f, 53.8f, -11.6f, 54.6f, -11.8f, 60f, -9.4f, 67f, -8.7f,
        84f, -9.5f, 104f, -10.5f, 124f, -11.2f, 144f, -11.6f, 154f, -12f, 161f, -13.4f, 168f, -12.7f, 178f, -10.4f, 188f, -7.6f,
        196f, -4.6f, 200.5f, -1.4f, 200.8f, 1.6f, 197.6f, 6f, 190f, 10f, 180f, 13.4f, 166f, 16.2f, 150f, 17.6f, 132f, 17.6f,
        114f, 16f, 96f, 13.2f, 78f, 9.8f, 60f, 6.8f, 46f, 4.8f, 34f, 3.4f, 22f, 2.6f,
    ),
    yaw = -.34f,
    pitch = .2f,
    rise = SWIM,
)
private val FLIPPER = pointsOf(
    -2f, 3.2f, 5f, 4.2f, 12f, 3.9f, 19f, 2.4f, 26.5f, -1.8f, 26.5f, -1.8f, 19f, -3f, 11f, -3.9f, 4f, -3.8f, -2f, -3f,
)
private val FLUKE = mirrored(
    pointsOf(-4f, 1.4f, 1f, 3f, 5f, 8f, 9.5f, 15f, 14f, 21.5f, 19.5f, 28.5f, 19.5f, 28.5f, 17.4f, 21f, 15f, 12f, 15.6f, 5f, 12.8f, 0f),
)
private val MOUTH = pointsOf(200.3f, -.6f, 193f, -1.4f, 184f, -1f, 175f, 1f, 167.5f, 4.4f, 163f, 8.4f)
private val UPPER_JAW = pointsOf(199f, -2.2f, 190f, -3f, 180f, -3.4f, 170f, -3.6f, 163f, -5f, 170f, -8.4f, 180f, -7.6f, 190f, -5.6f)
private val SPOTS = speckles(seed = 1980, count = 110, x = 30f..192f, v = -.9f..0.5f, largest = 1.9f)

/** 대왕고래. 곁의 사람은 고래를 30m 로 볼 때의 크기다. */
internal val BlueWhalePicture = SeaCreaturePicture(Rect(-108f, -58f, 106f, 54f), stillAt = 2.2f) { t ->
    moved(radians = -.055f) {
        diver(t)
        blueWhale(BODY.pose(t), t)
    }
}

private fun SeaPen.blueWhale(body: SpineBody.Pose, t: Float) {
    val flap = sin(SWIM.beat * t * .5f + 1) * .16f
    fill(body.fin(146f, 9f, -7f, 1.02f + flap * .5f, .42f + flap, FLIPPER), Color(0xFF1D425C))
    tailFluke(body, SWIM.tailTurn(t, .62f), FLUKE, Color(0xFF295470), Color(0xFF3F7391), ridge = Color(0xFF7FB0C6))
    roundBody(body, Color(0xFF2F5D7B), Color(0xFF44789A), Color(0xFF6F9FB8), Color(0xFFA9C9D6))
    fill(body.belly(26f, 197f) { f, x -> lerp(.42f, .16f, ease(f)) + .05f * sin(x * .11f) }, Color(0xFFC3DBE3), alpha = .26f)
    fill(body.belly(34f, 195f) { f, x -> lerp(.68f, .5f, f) + .04f * sin(x * .13f + 1) }, Color(0xFFDCEBEF), alpha = .24f)
    fill(body.back(24f, 190f) { f, x -> lerp(-.5f, -.35f, f) + .05f * sin(x * .09f) }, Color(0xFF1C4059), alpha = .3f)
    speckle(body, SPOTS, Color(0xFFB5D5E0), alpha = .3f)
    throatPleats(body, Color(0xFF54829A), width = .55f, alpha = .62f, count = 10, lowest = .07f..0.46f, end = 104f, middleEnd = 86f)
    line(body.shape(MOUTH), Color(0xFF1D4058), width = .9f, alpha = .9f)
    fill(body.shape(UPPER_JAW), Color(0xFF6D9DB6), alpha = .32f)
    whaleEye(body.at(162.6f, 3.4f), radius = 1.1f, socket = Color(0xFF2B526B))
    rimLight(body, 30f, 196f, Color(0xFFD8F2F8), width = .7f)
    shimmer(body, t, from = 44f, span = 140f, Color(0xFF8FD0E6), alpha = .17f)
    val near = body.fin(148f, 10f, 10f, 1 + flap * .5f, .5f + flap, FLIPPER)
    fill(near, gradient(near[1], near[4], Color(0xFF4A7D9B), Color(0xFF2C5673)))
    line(near.first(5), Color(0xFFBFE0EA), width = .6f, alpha = .4f)
}

/** 목에서 배로 이어지는 주름. 가운데 주름일수록 뒤쪽까지 간다. */
internal fun SeaPen.throatPleats(
    body: SpineBody.Pose,
    color: Color,
    width: Float,
    alpha: Float,
    count: Int,
    lowest: ClosedFloatingPointRange<Float>,
    end: Float,
    middleEnd: Float,
) = lines(color, width, alpha) {
    repeat(count) { pleat ->
        val f = pleat / (count - 1f)
        val v = sin(lerp(lowest.start, lowest.endInclusive, f) * PI.toFloat())
        val from = lerp(end, middleEnd, sin(f * PI.toFloat()))
        open(points(9) { lerp(from, 196.5f, it / 8f).let { x -> body.skin(x, lerp(v, lerp(.38f, .72f, v), ease((x - 175) / 23))) } })
    }
}

private fun SeaPen.diver(t: Float) = moved(to = Offset(66f, -36f + sin(t * .9f) * .8f), radians = -.12f, scale = .76f) {
    val suit = Color(0xFFF2B84B)
    val kick = sin(t * 4.4f) * .34f
    for (side in floatArrayOf(1f, -1f)) {
        val swing = side * kick
        leg(joints(Offset(-4.6f, .4f), PI.toFloat() + swing, 3.4f, 0f, 3.2f, -swing * .5f, 2.6f, swing * .4f + .1f), suit, 1.25f, 1f)
    }
    line(pointsOf(1.6f, .1f, -1.6f, -.1f, -4.8f, .4f), suit, width = 2.1f)
    line(pointsOf(.6f, -1.5f, -2.8f, -1.4f), Color(0xFFDFE9EE), width = 1.3f)
    leg(joints(Offset(1f, .3f), 1f, 2f, 0f, 2.4f, -.9f), suit, 1f, .8f)
    dot(Offset(3f, -.4f), 1.15f, Color(0xFFF6D3B0))
    dot(Offset(3.5f, -.5f), .75f, .6f, Color(0xFF0C2233))
    repeat(3) {
        val rise = (t * .7f + it * .33f) % 1
        dot(Offset(3.2f + sin(rise * 9 + it) * .8f, -2 - rise * 11), .35f + rise * .5f, Color(0xFFDFF6FF), alpha = .6f)
    }
}
