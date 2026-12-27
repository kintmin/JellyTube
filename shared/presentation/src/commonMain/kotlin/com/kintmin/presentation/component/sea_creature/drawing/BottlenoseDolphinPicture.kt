package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.sin

private val SWIM = SwimmingWave(period = 1.9f, waves = .72f, base = .9f, widening = 15f, power = 2.1f)
private val BODY = SpineBody(
    pointsOf(
        17f, -1f, 25f, -3.2f, 35f, -5.6f, 48f, -8.4f, 62f, -11.2f, 78f, -14.2f, 94f, -16.6f, 112f, -18.2f, 130f, -18.4f, 148f, -17.4f,
        162f, -16f, 173f, -14.4f, 181f, -11.8f, 187f, -8f, 190.4f, -3.6f, 194f, -1.8f, 199f, -.8f, 201.4f, .8f, 201.2f, 3f, 199.4f, 4.6f,
        193f, 5.2f, 186f, 6f, 178f, 7.8f, 168f, 10.6f, 156f, 13.8f, 142f, 16.8f, 126f, 18.8f, 110f, 19.2f, 94f, 17.8f, 78f, 14.6f,
        62f, 11f, 48f, 7.8f, 35f, 4.9f, 25f, 2.8f, 17f, .8f,
    ),
    yaw = -.3f,
    pitch = .16f,
    rise = SWIM,
)
private val FLIPPER = pointsOf(-2f, 5.4f, 5f, 7f, 12f, 6.2f, 19f, 2.8f, 26f, -4f, 26f, -4f, 18f, -4.8f, 10f, -5f, 3f, -4.6f, -2f, -4f)
private val FLUKE = mirrored(
    pointsOf(-4f, 1.6f, 1f, 3.2f, 5f, 8f, 9f, 14f, 13.6f, 20f, 18.8f, 24.4f, 18.8f, 24.4f, 17f, 17f, 14.8f, 9.6f, 15f, 4f, 12.4f, 0f),
)
private val DORSAL_FIN = pointsOf(
    119f, -17f, 109f, -24f, 100f, -30.4f, 91f, -34.6f, 86.4f, -35f, 86.4f, -35f, 89.6f, -29f, 91.6f, -23f, 90.6f, -15f,
)

/** 눈에서 가슴지느러미로 내려가는 줄무늬. */
private val EYE_STRIPE = pointsOf(176f, 1.4f, 166f, 3f, 156f, 6.4f, 156f, 9f, 166f, 6f, 176f, 3.4f)
private val BEAK_LIGHT = pointsOf(199.6f, 0f, 194f, -.8f, 190.6f, -1.8f, 187f, -5f, 184f, -6f, 187f, .2f, 192f, 1f, 198f, 1.2f)
private val MOUTH = pointsOf(200.4f, 1.8f, 196f, 1.8f, 190f, 2.2f, 184f, 2.4f, 178.6f, .2f)
private val BEAK_CREASE = pointsOf(191f, -3.4f, 189.4f, -.4f, 189.6f, 2f)

private const val WHISTLE_CYCLE_SECONDS = 6.4f
private const val BUBBLE_SECONDS = 1.7f

/** 큰돌고래. 숨구멍에서 방울이 휘파람 소리의 오르내림을 따라 줄지어 나온다. */
internal val BottlenoseDolphinPicture = SeaCreaturePicture(Rect(-116f, -62f, 116f, 66f), stillAt = 5.4f) { t ->
    moved(radians = -.05f) {
        dolphin(BODY.pose(t), t)
        repeat(18) {
            val since = t % WHISTLE_CYCLE_SECONDS - .3f - it * .075f
            val f = since / BUBBLE_SECONDS
            if (f <= 0 || f >= 1) return@repeat
            val pitch = 6 * ease(since * 2) * sin(it * .62f)
            val radius = (.7f + .9f * sin(f * PI.toFloat())) * (1 - f * f)
            // 방울은 나온 자리에 두고 가므로 그때의 숨구멍에서 센다.
            val from = BODY.pose(t - since).blowhole
            dot(from - Offset(3 + since * 27, 4 + since * 13 + pitch), radius, Color(0xFFE2F8FF), alpha = .7f)
        }
    }
}

private val SpineBody.Pose.blowhole: Offset get() = at(164f, top(164f) + 1)

private fun SeaPen.dolphin(body: SpineBody.Pose, t: Float) {
    val flap = sin(SWIM.beat * t * .5f) * .2f
    fill(body.fin(151f, 9f, -6f, .98f + flap * .4f, .5f + flap, FLIPPER), Color(0xFF33495A))
    tailFluke(body, SWIM.tailTurn(t, .66f), FLUKE, Color(0xFF344A5C), Color(0xFF58748A), ridge = Color(0xFF9BB6C6))
    val fin = body.shape(DORSAL_FIN)
    fill(fin, gradient(Offset(fin[0].x, 0f), Offset(fin[5].x, 0f), Color(0xFF56738A), Color(0xFF30485B)))
    line(fin.first(5), Color(0xFFB9D6E2), width = .8f, alpha = .4f)
    roundBody(body, Color(0xFF3B566B), Color(0xFF6B899D), Color(0xFFABC0CA), Color(0xFFF3F6F4))
    fill(body.belly(30f, 199f) { f, x -> lerp(.5f, .28f, ease(f)) + .05f * sin(x * .1f) }, Color(0xFFF2F6F5), alpha = .34f)
    fill(body.belly(44f, 197f) { f, x -> lerp(.74f, .5f, f) + .04f * sin(x * .12f + 1) }, Color(0xFFFFF4EE), alpha = .4f)
    fill(body.back(24f, 186f) { f, x -> lerp(-.42f, -.2f, sin(f * PI.toFloat())) + .05f * sin(x * .08f) }, Color(0xFF243B4D), alpha = .36f)
    fill(body.shape(EYE_STRIPE), Color(0xFF3D5A6E), alpha = .28f)
    rimLight(body, 30f, 188f, Color(0xFFE2F6FB))
    shimmer(body, t, from = 44f, span = 132f, Color(0xFFA7E0F2), alpha = .17f)
    fill(body.shape(BEAK_LIGHT), Color(0xFFDFEEF3), alpha = .22f)
    line(body.shape(MOUTH), Color(0xFF22394A), width = 1f, alpha = .85f)
    line(body.shape(BEAK_CREASE), Color(0xFF22394A), width = .6f, alpha = .4f)
    whaleEye(body.at(174.6f, -1.8f), radius = 1.55f, socket = Color(0xFF2C4557))
    dot(body.blowhole, 1.9f, .7f, Color(0xFF16293A), alpha = .8f)
    val near = body.fin(152f, 10f, 10f, .96f + flap * .4f, .5f + flap, FLIPPER)
    fill(near, gradient(near[1], near[4], Color(0xFF64839A), Color(0xFF344D60)))
    line(near.first(5), Color(0xFFCFE6EE), width = .7f, alpha = .4f)
}
