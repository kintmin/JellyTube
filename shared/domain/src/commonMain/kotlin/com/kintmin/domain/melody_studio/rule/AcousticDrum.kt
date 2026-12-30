package com.kintmin.domain.melody_studio.rule

/** 녹음에서 잰 북 하나. 녹음은 앱에 없다. 크기와 위상은 채가 떨어지는 순간([contactSeconds])의 값이고, 뒤의 여섯은 [BandNoise] 의 대역마다 하나다. */
internal class MeasuredDrum(
    val contactSeconds: Double,
    val hertz: DoubleArray,
    val loss: DoubleArray,
    val cosine: DoubleArray,
    val sine: DoubleArray,
    val tap: DoubleArray,
    val tapDecay: DoubleArray,
    val rattle: DoubleArray,
    val rattleRise: DoubleArray,
    val rattleDecay: DoubleArray,
)

/**
 * 북 하나를 어떻게 치고 다듬는가. [tapGrowth] 와 [rattleGrowth] 는 1dB 세게 칠 때 그 소리가 몇 dB 커지는지, [buzz] 는 스네어 줄이
 * 막의 떨림에 맞춰 오르내리는 대역마다의 깊이, [bend] 는 가장 세게 칠 때 처음에 높아지는 정도다.
 */
internal class AcousticDrum(
    val measured: MeasuredDrum,
    val level: Double,
    val tapGrowth: Double,
    val rattleGrowth: Double,
    val buzz: DoubleArray = DoubleArray(BandNoise.BANDS),
    val bend: Double = 0.0,
    val bendSeconds: Double = 0.0,
    /** 대역마다 더하는 dB. */
    val tapTone: DoubleArray = DoubleArray(BandNoise.BANDS),
    val rattleTone: DoubleArray = DoubleArray(BandNoise.BANDS),
    val rattleLength: Double = 1.0,
    /** 치는 순간을 여러 배음이 서로 지우며 만드는 북은, 칠 때마다의 차이를 이웃한 배음끼리 함께 준다. 따로 주면 그 모양이 깨져 거칠어진다. */
    val isCoupled: Boolean = false,
    /** 배음의 높이에 따라 더하는 dB. */
    val body: (Double) -> Double = { 0.0 },
    /** 배음의 높이에 따라 울림을 몇 배로 늘리는가. */
    val ring: (Double) -> Double = { 1.0 },
)

/** 줄이 없는 자리는 null 이다. */
internal fun acousticDrumOf(midi: Int): AcousticDrum? = when (midi) {
    36 -> ACOUSTIC_KICK
    38 -> ACOUSTIC_SNARE
    else -> null
}

// level 은 같은 연주에서 8비트 드럼과 귀에 느껴지는 크기(ITU-R BS.1770)가 같은 값이다

/** 담요로 막은 24인치 킥(Big Rusty Drums, CC0). 음반에서처럼 가운데를 덜고, 바닥의 울림과 채가 치는 "딱" 소리를 키운다. */
internal val ACOUSTIC_KICK = AcousticDrum(
    MeasuredDrum(
        contactSeconds = 0.006,
        hertz = doubleArrayOf(
            28.147, 34.663, 51.529, 53.689, 61.989, 75.997, 86.499, 108.33, 117.36, 124.16,
            143.68, 145.3, 176.73, 183.41, 223.51, 287.68, 315.69, 333.07, 474.51,
        ),
        loss = doubleArrayOf(
            8.971, 50.92, 24.31, 60.41, 8.651, 70.78, 16.72, 21.12, 37.8, 8.832,
            8.158, 43.77, 12.63, 38.45, 133.5, 7.645, 23.55, 87.61, 167.6,
        ),
        cosine = doubleArrayOf(
            0.05752, -0.1065, -0.1152, 0.6275, 0.01241, -0.1021, 0.006033, -0.04129, 0.106, -0.008461,
            -0.001204, 0.04552, 0.01318, 0.07317, 0.04507, 0.007845, 0.01077, -0.02446, -0.01179,
        ),
        sine = doubleArrayOf(
            -0.01809, -0.3165, -0.04391, 0.3911, -0.001257, 0.218, 0.05667, 0.05378, 0.06006, 0.008119,
            -0.01219, 0.05086, 0.0285, 0.01128, -0.01678, -0.005561, -0.0111, 0.004279, -0.00291,
        ),
        tap = doubleArrayOf(0.5904, 0.01022, 0.1334, 0.04742, 0.02904, 0.01882, 0.009998),
        tapDecay = doubleArrayOf(0.01396, 0.01947, 0.02, 0.02, 0.02, 0.02, 0.02),
        rattle = doubleArrayOf(0.1757, 0.009768, 0.05623, 0.01307, 0.0223, 0.0001755, 4.876e-05),
        rattleRise = doubleArrayOf(0.002, 0.002, 0.002015, 0.004436, 0.00758, 0.01239, 0.006869),
        rattleDecay = doubleArrayOf(0.12, 0.12, 0.12, 0.12, 0.1112, 0.09111, 0.1106),
    ),
    level = 0.296,
    tapGrowth = 1.4,
    rattleGrowth = 1.4,
    bend = 0.10,
    bendSeconds = 0.022,
    tapTone = doubleArrayOf(2.0, 6.0, 13.0, 22.0, 26.0, 22.0, 12.0),
    rattleTone = doubleArrayOf(-8.0, -8.0, -6.0, -4.0, -3.0, -6.0, -10.0),
    rattleLength = 0.6,
    body = { hz -> if (hz < 45) -6.0 else if (hz < 80) 3.0 else if (hz < 150) 0.0 else -5.0 },
    ring = { hz -> if (hz < 80) 2.2 else 0.9 },
)

/** 14x5 단풍나무 스네어(Frankensnare, CC0). 줄 소리를 줄인 만큼 작아지는 높은 소리를 [AcousticDrum.rattleTone] 으로 되살린다. */
internal val ACOUSTIC_SNARE = AcousticDrum(
    MeasuredDrum(
        contactSeconds = 0.0,
        hertz = doubleArrayOf(
            194.4, 227.0, 242.36, 258.4, 262.46, 273.28, 293.06, 333.45, 355.18, 361.52,
            374.55, 392.2, 414.89, 445.82, 456.18, 478.6, 497.86, 565.76, 571.64, 612.73,
            638.45, 662.51, 687.65, 711.77, 765.22, 829.49, 850.94, 888.9, 927.25, 1044.5,
            1169.9, 1257.1, 1305.4, 1430.9, 1599.6, 1700.0, 1787.9, 2511.8, 2742.7, 3293.1,
        ),
        loss = doubleArrayOf(
            163.8, 21.56, 20.85, 38.39, 17.68, 16.8, 15.74, 55.46, 12.02, 25.48,
            21.49, 17.99, 20.58, 43.61, 16.51, 59.42, 17.06, 148.4, 46.16, 25.58,
            21.32, 75.26, 49.11, 29.12, 53.05, 113.9, 54.29, 39.15, 44.84, 65.66,
            155.4, 111.0, 375.2, 176.0, 169.9, 192.4, 211.1, 340.2, 379.2, 460.4,
        ),
        cosine = doubleArrayOf(
            -0.07449, 0.07732, 0.07091, 0.2181, 0.09218, -0.03008, 0.006214, -0.0904, -0.01372, -0.07569,
            0.01995, -0.00258, -0.001588, 0.06715, 0.02544, 0.1603, -0.002882, -0.3488, 0.0401, 0.00497,
            -0.008946, 0.0615, 0.01548, 0.003811, -0.01807, -0.1445, 0.005154, 0.0567, 0.03553, 0.02926,
            0.08805, 0.1621, -0.1853, -0.2122, -0.06817, -0.04455, 0.05909, -0.03637, 0.04181, 0.01798,
        ),
        sine = doubleArrayOf(
            -0.1369, 0.008227, 0.04094, 0.2343, -0.1004, 0.02266, 0.03167, -0.01263, 0.01135, 0.06342,
            0.06775, -0.06202, -0.02922, 0.2077, 0.0371, -0.1706, 0.03266, -0.2824, 0.09601, -0.03448,
            -0.03385, 0.08727, -0.06962, -0.09045, 0.03549, 0.02713, 0.07548, 0.01799, -0.03268, -0.005375,
            -0.02482, 0.04643, -0.3801, 0.04757, -0.02224, 0.08795, 0.06405, 0.01107, 0.03476, -0.008169,
        ),
        tap = doubleArrayOf(0.3581, 0.1915, 0.1103, 0.1026, 0.0001, 0.0001, 0.02063),
        tapDecay = doubleArrayOf(0.002864, 0.01937, 0.02, 0.02, 0.02, 0.0008, 0.0008),
        rattle = doubleArrayOf(0.3906, 0.3029, 0.392, 0.5344, 0.6044, 0.4111, 0.0001),
        rattleRise = doubleArrayOf(0.0007685, 0.0006275, 0.005468, 0.009819, 0.01093, 0.012, 0.012),
        rattleDecay = doubleArrayOf(0.14, 0.08144, 0.0873, 0.03897, 0.05465, 0.04572, 0.012),
    ),
    level = 0.806,
    tapGrowth = 0.95,
    rattleGrowth = 0.92,
    buzz = doubleArrayOf(0.0, 0.0, 0.0, 0.2, 0.4, 0.45, 0.45),
    rattleTone = doubleArrayOf(0.0, 0.0, 1.0, 2.0, 2.0, 2.0, 2.0),
    rattleLength = 0.82,
    isCoupled = true,
)
