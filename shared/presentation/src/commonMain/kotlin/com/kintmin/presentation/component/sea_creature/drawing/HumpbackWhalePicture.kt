package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.util.lerp
import kotlin.math.sin

private val SWIM = SwimmingWave(period = 4.4f, waves = .6f, base = .9f, widening = 12f, power = 2.2f)
private val BODY = SpineBody(
    pointsOf(
        17f, -1.2f, 25f, -3.8f, 36f, -6.8f, 50f, -10f, 60f, -13.6f, 65f, -17.4f, 68f, -18.2f, 73f, -16.2f, 84f, -17.2f, 100f, -18.8f,
        118f, -19.8f, 136f, -19.8f, 150f, -19.6f, 158f, -20.2f, 168f, -18f, 180f, -13.4f, 190f, -8.4f, 197f, -3.8f, 200.6f, 0f,
        200.6f, 4.4f, 196.4f, 10f, 188f, 15.6f, 177f, 20.2f, 163f, 23.6f, 148f, 24.8f, 132f, 23.8f, 114f, 20.8f, 96f, 16.8f,
        78f, 12.6f, 60f, 8.8f, 46f, 6.4f, 34f, 4.8f, 25f, 3.4f, 17f, 1f,
    ),
    yaw = -.36f,
    pitch = .17f,
    rise = SWIM,
)

/** 몸길이의 삼분의 일이나 되는 가슴지느러미. 앞 가장자리는 혹 때문에 울퉁불퉁하다. */
private val FLIPPER = pointsOf(
    -4f, 5.4f, 4f, 7.4f, 10f, 6.2f, 16f, 7.6f, 22f, 6f, 28f, 7f, 34f, 5.2f, 40f, 6f, 46f, 3.8f, 52f, 3.6f, 57f, .4f, 61f, -4.4f, 61f, -4.4f,
    54f, -5.6f, 44f, -6f, 33f, -6.2f, 22f, -6.4f, 10f, -6.4f, -4f, -5f,
)
private const val FLIPPER_TIP = 11
private val FLUKE = mirrored(
    pointsOf(
        -4f, 1.8f, 1f, 3.8f, 5f, 9.6f, 9f, 17f, 13.4f, 24.6f, 19.6f, 32.4f, 19.6f, 32.4f, 18.4f, 27.6f, 19f, 23.6f, 16.8f, 20f,
        17.6f, 15.4f, 15.6f, 11.4f, 16.6f, 6.4f, 13f, 0f,
    ),
)
private val KNOBS = pointsOf(
    197f, -2.4f, 191f, -6f, 184.4f, -9.4f, 177f, -12.4f, 169.6f, -15f, 194f, -.8f, 187f, -4f, 180f, -6.4f, 172.6f, -8.8f,
    197.6f, 6.8f, 191.4f, 9.4f, 184.4f, 11.2f, 199.4f, 4.4f,
)
private val MOUTH = pointsOf(199.8f, 2f, 194f, 1.6f, 185f, 2.2f, 176f, 4.6f, 168f, 8.6f, 163.6f, 13f)
private val SCARS = speckles(seed = 31, count = 46, x = 34f..160f, v = -.8f..0.3f, largest = 1.5f)

/** 혹등고래. 긴 가슴지느러미를 천천히 젓는다. */
internal val HumpbackWhalePicture = SeaCreaturePicture(Rect(-116f, -58f, 116f, 78f), stillAt = 2.6f) { t ->
    moved(to = Offset(0f, -8f), radians = -.05f) { humpback(BODY.pose(t), t) }
}

private fun SeaPen.humpback(body: SpineBody.Pose, t: Float) {
    val row = sin(SWIM.beat * t * .5f) * .34f
    val far = body.fin(146f, 12f, -7f, .86f - row * .5f, .62f + row, FLIPPER)
    fill(far, gradient(far[1], far[FLIPPER_TIP], Color(0xFF26394A), Color(0xFF7F98A6)))
    tailFluke(body, SWIM.tailTurn(t, .64f), FLUKE, Color(0xFF1D2F3F), Color(0xFF365064), ridge = Color(0xFF7FA2B5))
    roundBody(body, Color(0xFF2B4356), Color(0xFF3B566B), Color(0xFF5C7A8D), Color(0xFFC5D6DC))
    fill(body.belly(110f, 199f) { f, _ -> lerp(.62f, .2f, ease(f)) }, Color(0xFFE6EFF0), alpha = .42f)
    fill(body.belly(30f, 196f) { f, x -> lerp(.7f, .52f, f) + .04f * sin(x * .13f) }, Color(0xFFD6E3E7), alpha = .24f)
    fill(body.back(24f, 190f) { f, x -> lerp(-.46f, -.3f, f) + .06f * sin(x * .1f) }, Color(0xFF13222F), alpha = .4f)
    throatPleats(body, Color(0xFF4B687A), width = .95f, alpha = .7f, count = 9, lowest = .12f..0.47f, end = 120f, middleEnd = 104f)
    speckle(body, SCARS, Color(0xFFA9C3CF), alpha = .26f)
    rimLight(body, 30f, 196f, Color(0xFFD4F0F8))
    shimmer(body, t, from = 44f, span = 140f, Color(0xFF86CBE2), alpha = .16f)
    line(body.shape(MOUTH), Color(0xFF12212D), width = 1f, alpha = .85f)
    val knobs = body.shape(KNOBS)
    for (index in 0 until knobs.size) {
        dot(knobs[index] + Offset(.3f, .5f), 1.2f, Color(0xFF101D28), alpha = .5f)
        dot(knobs[index], 1.2f, Color(0xFF5F8093), alpha = .95f)
        dot(knobs[index] + Offset(-.1f, -.4f), .55f, Color(0xFFC4E2EC), alpha = .7f)
    }
    whaleEye(body.at(161f, 6.4f), radius = 1.2f, socket = Color(0xFF1C3040))
    val near = body.fin(148f, 14f, 12f, .8f - row * .5f, .66f + row, FLIPPER)
    val pale = Brush.linearGradient(
        0f to Color(0xFF5D7B8E),
        .3f to Color(0xFFC3D5DC),
        1f to Color(0xFFF1F7F8),
        start = near[1],
        end = near[FLIPPER_TIP],
    )
    fill(near, pale)
    line(near.first(FLIPPER_TIP), Color(0xFFFFFFFF), width = .8f, alpha = .5f)
}
