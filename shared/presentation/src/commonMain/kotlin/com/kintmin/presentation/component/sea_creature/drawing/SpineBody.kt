package com.kintmin.presentation.component.sea_creature.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.util.lerp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private const val LENGTH = 200f
private const val STEPS = 80
private const val SMOOTHING = 8

/** 보는 사람과의 거리. 이쪽으로 휜 데가 조금 크게 보인다. */
private const val EYE_DISTANCE = 900f

/** 코에서 [behind] 만큼 뒤가 시각 [t] 에 밀려난 거리(x)와 그 자리의 기울기(y). */
internal fun interface SpineBend {
    fun at(behind: Float, t: Float): Offset
}

/** 꼬리로 갈수록 커지며 지나가는 물결. [period] 초에 한 번 치고, 몸 하나에 물결이 [waves] 개 든다. */
internal class SwimmingWave(
    period: Float,
    waves: Float,
    private val base: Float,
    private val widening: Float,
    private val power: Float,
) : SpineBend {
    val beat = TAU / period
    private val wave = TAU * waves / LENGTH

    override fun at(behind: Float, t: Float): Offset {
        val phase = beat * t - wave * behind
        val reach = max(0f, behind) / LENGTH
        val swing = base + widening * reach.pow(power)
        val swingSlope = widening * power / LENGTH * reach.pow(power - 1)
        return Offset(swing * sin(phase), swing * wave * cos(phase) - swingSlope * sin(phase))
    }

    /** 꼬리지느러미가 몸보다 한 박자 늦게 젖혀지는 각. */
    fun tailTurn(t: Float, most: Float): Float = most * cos(beat * t - wave * LENGTH * .89f)
}

/**
 * 등뼈가 휘며 헤엄치는 몸. [outline] 은 쉬는 자세의 옆모습이고 꼬리가 0, 코가 200 이다.
 * 고래는 위아래([rise])로, 물고기는 좌우([sway])로 휜다. [yaw] 와 [pitch] 는 보는 방향이다.
 */
internal class SpineBody(
    private val outline: Points,
    yaw: Float,
    pitch: Float,
    private val rise: SpineBend = STRAIGHT,
    private val sway: SpineBend = STRAIGHT,
) {
    private val cosYaw = cos(yaw)
    private val sinYaw = sin(yaw)
    private val cosPitch = cos(pitch)
    private val sinPitch = sin(pitch)
    private val tops = FloatArray(STEPS + 1)
    private val bottoms = FloatArray(STEPS + 1)
    private val middles: FloatArray

    init {
        for (step in 0..STEPS) {
            // 양 끝은 윤곽이 한 점으로 모여 등과 배를 가를 수 없다.
            val x = (step * LENGTH / STEPS).coerceIn(22.2f, 199f)
            var top = Float.MAX_VALUE
            var bottom = -Float.MAX_VALUE
            for (index in 0 until outline.size) {
                val a = outline[index]
                val b = outline[(index + 1) % outline.size]
                if (a.x == b.x || (a.x - x) * (b.x - x) > 0) continue
                val y = lerp(a.y, b.y, (x - a.x) / (b.x - a.x))
                top = min(top, y)
                bottom = max(bottom, y)
            }
            tops[step] = top
            bottoms[step] = bottom
        }
        middles = FloatArray(STEPS + 1) { step ->
            val near = max(0, step - SMOOTHING)..min(STEPS, step + SMOOTHING)
            near.sumOf { (tops[it] + bottoms[it]) / 2.0 }.toFloat() / near.count()
        }
    }

    fun top(x: Float): Float = read(tops, x)
    fun bottom(x: Float): Float = read(bottoms, x)

    private fun read(table: FloatArray, x: Float): Float {
        val at = (x / LENGTH).coerceIn(0f, 1f) * STEPS
        val index = min(STEPS - 1, at.toInt())
        return lerp(table[index], table[index + 1], at - index)
    }

    fun pose(t: Float) = Pose(t)

    /** 시각 [t] 의 자세. 쉬는 자세의 자리를 주면 휜 몸에서의 자리를 돌려준다. */
    inner class Pose(private val t: Float) {
        // 등뼈 위의 한 자리와 그 자리의 기울기. 기울기로 앞, 아래, 옆의 방향이 정해진다.
        private var x = 0f
        private var y = 0f
        private var z = 0f
        private var rising = 0f
        private var swaying = 0f
        private var level = 1f
        private var facing = 1f

        private fun standAt(along: Float) {
            val up = rise.at(LENGTH - along, t)
            val side = sway.at(LENGTH - along, t)
            x = along
            y = read(middles, along) + up.x
            z = side.x
            rising = up.y
            swaying = side.y
            level = 1 / hypot(1f, rising)
            facing = 1 / hypot(1f, swaying)
        }

        private fun reach(forward: Float, down: Float, aside: Float): Offset {
            val px = x + level * facing * forward - rising * level * down - swaying * facing * aside - LENGTH / 2
            val py = y + rising * level * forward + level * down
            val pz = z + swaying * facing * forward + facing * aside
            val near = pz * cosYaw - px * sinYaw
            val scale = EYE_DISTANCE / (EYE_DISTANCE - near)
            return Offset((px * cosYaw + pz * sinYaw) * scale, (py * cosPitch + near * sinPitch) * scale)
        }

        fun at(x: Float, y: Float, z: Float = 0f): Offset {
            standAt(x)
            return reach(forward = 0f, down = y - read(middles, x), aside = z)
        }

        /** 등이 -1, 배가 1 인 [v] 의 자리. */
        fun skin(x: Float, v: Float): Offset = at(x, lerp(top(x), bottom(x), (v + 1) / 2))

        fun top(x: Float): Float = this@SpineBody.top(x)
        fun bottom(x: Float): Float = this@SpineBody.bottom(x)

        fun outline(): Points = shape(outline)
        fun shape(rest: Points): Points = points(rest.size) { at(rest[it].x, rest[it].y) }

        /** [from] 에서 [to] 까지 [upper] 와 [lower] 사이의 띠. 값은 등이 -1, 배가 1 이고, f 는 띠의 어디쯤인지다. */
        inline fun band(
            from: Float,
            to: Float,
            upper: (f: Float, x: Float) -> Float,
            lower: (f: Float, x: Float) -> Float,
            steps: Int = 22,
        ): Points {
            val band = Points(steps * 2 + 2)
            val under = Points(steps + 1)
            for (step in 0..steps) {
                val f = step / steps.toFloat()
                val x = lerp(from, to, f)
                band.add(skin(x, upper(f, x)))
                under.add(skin(x, lower(f, x)))
            }
            band.addReversed(under)
            return band
        }

        inline fun belly(from: Float, to: Float, upper: (f: Float, x: Float) -> Float): Points = band(from, to, upper, { _, _ -> .98f })
        inline fun back(from: Float, to: Float, lower: (f: Float, x: Float) -> Float): Points = band(from, to, { _, _ -> -.97f }, lower)

        /** 옆구리에 붙은 지느러미. [sweep] 만큼 뒤로 젖히고 [droop] 만큼 아래로 내린다. [z] 가 음수면 저쪽 옆구리다. */
        fun fin(x: Float, y: Float, z: Float, sweep: Float, droop: Float, rest: Points): Points {
            standAt(x)
            val down = y - read(middles, x)
            val side = if (z < 0) -1 else 1
            return points(rest.size) {
                val (outward, forward) = rest[it]
                val spread = cos(sweep) * outward + sin(sweep) * forward
                reach(cos(sweep) * forward - sin(sweep) * outward, down + spread * sin(droop), z + side * spread * cos(droop))
            }
        }

        /** 고래의 꼬리지느러미. [turn] 만큼 젖히고 [roll] 만큼 세운다. */
        fun fluke(x: Float, turn: Float, rest: Points, roll: Float = 0f): Points {
            standAt(x)
            return points(rest.size) {
                val (back, wide) = rest[it]
                reach(-back * cos(turn), wide * sin(roll) - back * sin(turn), wide * cos(roll))
            }
        }

        /** 물고기의 꼬리지느러미. [root] 뒤가 [turn] 만큼 옆으로 꺾인다. */
        fun tailFan(root: Float, turn: Float, rest: Points): Points = points(rest.size) {
            val behind = max(0f, root - rest[it].x)
            if (behind == 0f) at(rest[it].x, rest[it].y) else at(root - behind * cos(turn), rest[it].y, behind * sin(turn))
        }

        /** 옆구리가 이쪽으로 돌아선 정도. 저쪽으로 돌아섰으면 음수다. */
        fun turned(x: Float): Float {
            standAt(x)
            return -swaying * facing
        }
    }

    private companion object {
        val STRAIGHT = SpineBend { _, _ -> Offset.Zero }
    }
}
